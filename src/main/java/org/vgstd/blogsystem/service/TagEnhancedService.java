package org.vgstd.blogsystem.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vgstd.blogsystem.dto.*;
import org.vgstd.blogsystem.entity.*;
import org.vgstd.blogsystem.repository.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 标签管理增强服务
 * 支持：批量操作、层级分组、合并与冲突检测、智能推荐与自动关联
 */
@Service
public class TagEnhancedService {

    private final TagRepository tagRepository;
    private final TagGroupRepository tagGroupRepository;
    private final ArticleTagRepository articleTagRepository;
    private final CategoryTagBindingRepository categoryTagBindingRepository;

    public TagEnhancedService(TagRepository tagRepository,
                              TagGroupRepository tagGroupRepository,
                              ArticleTagRepository articleTagRepository,
                              CategoryTagBindingRepository categoryTagBindingRepository) {
        this.tagRepository = tagRepository;
        this.tagGroupRepository = tagGroupRepository;
        this.articleTagRepository = articleTagRepository;
        this.categoryTagBindingRepository = categoryTagBindingRepository;
    }

    // ==================== 标签组管理 ====================

    public List<TagGroupDTO> getAllGroups() {
        List<TagGroup> groups = tagGroupRepository.findAllByOrderBySortOrderAsc();
        return groups.stream().map(g -> {
            TagGroupDTO dto = new TagGroupDTO();
            dto.setId(g.getId());
            dto.setName(g.getName());
            dto.setColor(g.getColor());
            dto.setSortOrder(g.getSortOrder());
            dto.setCreateTime(g.getCreateTime());
            List<Tag> tags = tagRepository.findByGroupId(g.getId());
            dto.setTags(tags.stream()
                    .map(t -> new TagBriefDTO(t.getId(), t.getName(), t.getColor(), t.getArticleCount()))
                    .collect(Collectors.toList()));
            return dto;
        }).collect(Collectors.toList());
    }

    public TagGroup getGroupById(Long id) {
        return tagGroupRepository.findById(id).orElse(null);
    }

    public TagGroup saveGroup(TagGroup group) {
        if (group.getSortOrder() == null) group.setSortOrder(0);
        return tagGroupRepository.save(group);
    }

    public TagGroup updateGroup(Long id, TagGroup group) {
        TagGroup existing = tagGroupRepository.findById(id).orElse(null);
        if (existing == null) return null;
        existing.setName(group.getName());
        existing.setColor(group.getColor());
        existing.setSortOrder(group.getSortOrder());
        return tagGroupRepository.save(existing);
    }

    @Transactional
    public void deleteGroup(Long id) {
        // 将组内标签的groupId置空
        List<Tag> tags = tagRepository.findByGroupId(id);
        for (Tag tag : tags) {
            tag.setGroupId(null);
            tagRepository.save(tag);
        }
        tagGroupRepository.deleteById(id);
    }

    // ==================== 批量创建标签 ====================

    @Transactional
    public List<Tag> batchCreate(TagBatchCreateRequest request) {
        List<Tag> created = new ArrayList<>();
        for (String name : request.getNames()) {
            if (name == null || name.trim().isEmpty()) continue;
            if (tagRepository.existsByName(name.trim())) continue; // 跳过重复名称
            Tag tag = new Tag();
            tag.setName(name.trim());
            tag.setColor(request.getColor() != null ? request.getColor() : "#409EFF");
            tag.setGroupId(request.getGroupId());
            tag.setArticleCount(0);
            created.add(tagRepository.save(tag));
        }
        return created;
    }

    // ==================== 批量编辑标签 ====================

    @Transactional
    public List<Tag> batchUpdate(TagBatchUpdateRequest request) {
        List<Tag> updated = new ArrayList<>();
        for (Long id : request.getIds()) {
            Tag tag = tagRepository.findById(id).orElse(null);
            if (tag == null) continue;
            if (request.getColor() != null) tag.setColor(request.getColor());
            if (request.getGroupId() != null) tag.setGroupId(request.getGroupId());
            updated.add(tagRepository.save(tag));
        }
        return updated;
    }

    // ==================== 批量删除标签 ====================

    @Transactional
    public Map<String, Object> batchDelete(List<Long> ids) {
        int successCount = 0;
        List<String> errors = new ArrayList<>();
        for (Long id : ids) {
            try {
                // 删除前清理关联数据
                articleTagRepository.findByTagId(id).forEach(at -> articleTagRepository.delete(at));
                categoryTagBindingRepository.deleteByTagId(id);
                tagRepository.deleteById(id);
                successCount++;
            } catch (Exception e) {
                errors.add("标签ID " + id + " 删除失败: " + e.getMessage());
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("successCount", successCount);
        result.put("errors", errors);
        return result;
    }

    // ==================== 标签合并与冲突检测 ====================

    /**
     * 冲突检测：检查合并操作是否会产生问题
     */
    public Map<String, Object> detectMergeConflicts(TagMergeRequest request) {
        Map<String, Object> result = new HashMap<>();
        List<String> warnings = new ArrayList<>();
        List<String> conflicts = new ArrayList<>();

        // 验证目标标签存在
        Tag targetTag = tagRepository.findById(request.getTargetTagId()).orElse(null);
        if (targetTag == null) {
            conflicts.add("目标标签不存在");
            result.put("canMerge", false);
            result.put("conflicts", conflicts);
            return result;
        }

        // 验证源标签存在
        List<Tag> sourceTags = tagRepository.findByIdIn(request.getSourceTagIds());
        if (sourceTags.size() != request.getSourceTagIds().size()) {
            conflicts.add("部分源标签不存在");
        }

        // 检测源标签是否包含目标标签
        if (request.getSourceTagIds().contains(request.getTargetTagId())) {
            conflicts.add("源标签不能包含目标标签自身");
        }

        // 统计影响的文章数
        Set<Long> affectedArticleIds = new HashSet<>();
        for (Long sourceId : request.getSourceTagIds()) {
            List<ArticleTag> atList = articleTagRepository.findByTagId(sourceId);
            for (ArticleTag at : atList) {
                affectedArticleIds.add(at.getArticleId());
            }
        }

        // 检测同一文章同时使用源标签和目标标签的情况（会产生重复关联）
        for (Long sourceId : request.getSourceTagIds()) {
            List<ArticleTag> sourceArticles = articleTagRepository.findByTagId(sourceId);
            List<ArticleTag> targetArticles = articleTagRepository.findByTagId(request.getTargetTagId());
            Set<Long> targetArticleIds = targetArticles.stream()
                    .map(ArticleTag::getArticleId).collect(Collectors.toSet());
            for (ArticleTag at : sourceArticles) {
                if (targetArticleIds.contains(at.getArticleId())) {
                    warnings.add("文章ID " + at.getArticleId() + " 同时关联源标签和目标标签，合并后将去重");
                }
            }
        }

        result.put("canMerge", conflicts.isEmpty());
        result.put("conflicts", conflicts);
        result.put("warnings", warnings);
        result.put("sourceTagCount", sourceTags.size());
        result.put("targetTagName", targetTag.getName());
        result.put("affectedArticleCount", affectedArticleIds.size());
        return result;
    }

    /**
     * 执行标签合并：将源标签的所有文章关联转移到目标标签，然后删除源标签
     */
    @Transactional
    public Map<String, Object> mergeTags(TagMergeRequest request) {
        Map<String, Object> result = new HashMap<>();
        Tag targetTag = tagRepository.findById(request.getTargetTagId()).orElse(null);
        if (targetTag == null) {
            result.put("success", false);
            result.put("message", "目标标签不存在");
            return result;
        }

        int totalMoved = 0;
        for (Long sourceId : request.getSourceTagIds()) {
            if (sourceId.equals(request.getTargetTagId())) continue;

            List<ArticleTag> sourceATs = articleTagRepository.findByTagId(sourceId);
            // 获取目标标签已有的文章关联，避免重复
            Set<Long> targetArticleIds = articleTagRepository.findByTagId(request.getTargetTagId())
                    .stream().map(ArticleTag::getArticleId).collect(Collectors.toSet());

            for (ArticleTag at : sourceATs) {
                if (!targetArticleIds.contains(at.getArticleId())) {
                    ArticleTag newAt = new ArticleTag();
                    newAt.setArticleId(at.getArticleId());
                    newAt.setTagId(request.getTargetTagId());
                    articleTagRepository.save(newAt);
                    totalMoved++;
                }
                // 删除旧的关联
                articleTagRepository.delete(at);
            }

            // 处理分类-标签绑定迁移
            List<CategoryTagBinding> bindings = categoryTagBindingRepository.findByTagId(sourceId);
            for (CategoryTagBinding binding : bindings) {
                if (!categoryTagBindingRepository.existsByCategoryIdAndTagId(
                        binding.getCategoryId(), request.getTargetTagId())) {
                    CategoryTagBinding newBinding = new CategoryTagBinding();
                    newBinding.setCategoryId(binding.getCategoryId());
                    newBinding.setTagId(request.getTargetTagId());
                    categoryTagBindingRepository.save(newBinding);
                }
                categoryTagBindingRepository.delete(binding);
            }

            // 删除源标签
            tagRepository.deleteById(sourceId);
        }

        // 更新目标标签的文章计数
        int newCount = articleTagRepository.countByTagId(request.getTargetTagId());
        targetTag.setArticleCount(newCount);
        tagRepository.save(targetTag);

        result.put("success", true);
        result.put("message", "合并成功");
        result.put("movedArticleCount", totalMoved);
        result.put("targetTagName", targetTag.getName());
        result.put("targetArticleCount", newCount);
        return result;
    }

    // ==================== 智能推荐与自动关联 ====================

    /**
     * 基于文章内容的标签智能推荐
     * 策略：根据标题/内容关键词匹配已有标签名称，以及基于共现频率推荐
     */
    public List<TagBriefDTO> recommendTags(TagRecommendRequest request) {
        List<Tag> allTags = tagRepository.findAll();
        Set<Long> existingIds = request.getExistingTagIds() != null
                ? new HashSet<>(request.getExistingTagIds()) : Collections.emptySet();
        int limit = request.getLimit() != null ? request.getLimit() : 5;

        String text = ((request.getTitle() != null ? request.getTitle() : "")
                + " " + (request.getContent() != null ? request.getContent() : "")).toLowerCase();

        // 基于关键词匹配打分
        Map<Long, Double> scores = new LinkedHashMap<>();
        for (Tag tag : allTags) {
            if (existingIds.contains(tag.getId())) continue;
            double score = 0;
            String tagName = tag.getName().toLowerCase();

            // 直接名称匹配
            if (text.contains(tagName)) {
                score += 10;
            }

            // 部分匹配
            for (String word : tagName.split("\\s+")) {
                if (word.length() >= 2 && text.contains(word)) {
                    score += 3;
                }
            }

            // 高频标签加权（文章数越多权重越高）
            score += Math.log1p(tag.getArticleCount()) * 0.5;

            if (score > 0) {
                scores.put(tag.getId(), score);
            }
        }

        // 基于共现频率的推荐：找出已有标签经常一起出现的其他标签
        Map<Long, Integer> coOccurrence = new HashMap<>();
        if (request.getExistingTagIds() != null && !request.getExistingTagIds().isEmpty()) {
            for (Long existingId : request.getExistingTagIds()) {
                List<ArticleTag> atList = articleTagRepository.findByTagId(existingId);
                for (ArticleTag at : atList) {
                    List<ArticleTag> sameArticleTags = articleTagRepository.findByArticleId(at.getArticleId());
                    for (ArticleTag sat : sameArticleTags) {
                        if (!existingIds.contains(sat.getTagId()) && !sat.getTagId().equals(existingId)) {
                            coOccurrence.merge(sat.getTagId(), 1, Integer::sum);
                        }
                    }
                }
            }
        }

        // 合并共现分数
        for (Map.Entry<Long, Integer> entry : coOccurrence.entrySet()) {
            scores.merge(entry.getKey(), Math.log1p(entry.getValue()) * 2, Double::sum);
        }

        // 按分数排序取 Top N
        List<Long> recommendedIds = scores.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(limit)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        List<Tag> recommendedTags = tagRepository.findByIdIn(recommendedIds);
        // 按分数排序
        Map<Long, Tag> tagMap = recommendedTags.stream()
                .collect(Collectors.toMap(Tag::getId, t -> t));

        return recommendedIds.stream()
                .filter(tagMap::containsKey)
                .map(id -> {
                    Tag t = tagMap.get(id);
                    return new TagBriefDTO(t.getId(), t.getName(), t.getColor(), t.getArticleCount());
                })
                .collect(Collectors.toList());
    }

    // ==================== 冲突检测工具 ====================

    /**
     * 检测标签名称是否已存在（创建/编辑时使用）
     */
    public boolean isNameConflict(String name, Long excludeId) {
        if (excludeId != null) {
            return tagRepository.existsByNameAndIdNot(name, excludeId);
        }
        return tagRepository.existsByName(name);
    }
}
