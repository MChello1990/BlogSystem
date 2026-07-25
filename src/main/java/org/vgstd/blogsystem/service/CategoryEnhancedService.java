package org.vgstd.blogsystem.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vgstd.blogsystem.dto.*;
import org.vgstd.blogsystem.entity.*;
import org.vgstd.blogsystem.repository.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 分类管理增强服务
 * 支持：多级树状结构动态调整、拖拽排序、双向绑定与联动筛选、有效性校验与孤立节点清理
 */
@Service
public class CategoryEnhancedService {

    private final CategoryRepository categoryRepository;
    private final CategoryTagBindingRepository categoryTagBindingRepository;
    private final TagRepository tagRepository;
    private final ArticleRepository articleRepository;
    private final ArticleTagRepository articleTagRepository;

    public CategoryEnhancedService(CategoryRepository categoryRepository,
                                   CategoryTagBindingRepository categoryTagBindingRepository,
                                   TagRepository tagRepository,
                                   ArticleRepository articleRepository,
                                   ArticleTagRepository articleTagRepository) {
        this.categoryRepository = categoryRepository;
        this.categoryTagBindingRepository = categoryTagBindingRepository;
        this.tagRepository = tagRepository;
        this.articleRepository = articleRepository;
        this.articleTagRepository = articleTagRepository;
    }

    // ==================== 增强版树状结构（含文章计数和绑定标签） ====================

    /**
     * 获取增强版分类树，包含文章计数和绑定的标签信息
     */
    public List<CategoryTreeNode> getEnhancedTree() {
        List<Category> all = categoryRepository.findAllByOrderBySortOrderAsc();
        if (all.isEmpty()) return Collections.emptyList();

        // 预加载所有分类-标签绑定
        List<CategoryTagBinding> allBindings = categoryTagBindingRepository.findAll();
        Map<Long, List<CategoryTagBinding>> bindingMap = allBindings.stream()
                .collect(Collectors.groupingBy(CategoryTagBinding::getCategoryId));

        // 预加载所有标签
        List<Tag> allTags = tagRepository.findAll();
        Map<Long, Tag> tagMap = allTags.stream().collect(Collectors.toMap(Tag::getId, t -> t));

        // 构建节点映射
        Map<Long, CategoryTreeNode> nodeMap = new LinkedHashMap<>();
        for (Category c : all) {
            CategoryTreeNode node = new CategoryTreeNode();
            node.setId(c.getId());
            node.setName(c.getName());
            node.setParentId(c.getParentId());
            node.setSortOrder(c.getSortOrder());
            node.setCreateTime(c.getCreateTime());
            node.setChildren(new ArrayList<>());
            node.setArticleCount((int) articleRepository.countByCategoryId(c.getId()));

            // 绑定标签
            List<CategoryTagBinding> bindings = bindingMap.getOrDefault(c.getId(), Collections.emptyList());
            node.setBoundTags(bindings.stream()
                    .map(b -> {
                        Tag t = tagMap.get(b.getTagId());
                        if (t != null) {
                            return new TagBriefDTO(t.getId(), t.getName(), t.getColor(), t.getArticleCount());
                        }
                        return null;
                    })
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList()));

            nodeMap.put(c.getId(), node);
        }

        // 构建树形结构
        List<CategoryTreeNode> roots = new ArrayList<>();
        for (Category c : all) {
            CategoryTreeNode node = nodeMap.get(c.getId());
            if (c.getParentId() == null || c.getParentId() == 0) {
                node.setDepth(0);
                roots.add(node);
            } else {
                CategoryTreeNode parent = nodeMap.get(c.getParentId());
                if (parent != null) {
                    node.setDepth(parent.getDepth() + 1);
                    parent.getChildren().add(node);
                } else {
                    // 父节点不存在，作为根节点
                    node.setDepth(0);
                    roots.add(node);
                }
            }
        }

        // 设置 hasChildren 标记
        for (CategoryTreeNode node : nodeMap.values()) {
            node.setHasChildren(!node.getChildren().isEmpty());
        }

        return roots;
    }

    // ==================== 拖拽排序 ====================

    /**
     * 批量更新分类排序（支持拖拽后的新排序）
     */
    @Transactional
    public List<Category> updateSortOrder(CategorySortRequest request) {
        List<Category> updated = new ArrayList<>();
        for (CategorySortRequest.SortItem item : request.getItems()) {
            Category category = categoryRepository.findById(item.getId()).orElse(null);
            if (category == null) continue;
            category.setSortOrder(item.getSortOrder());
            if (item.getParentId() != null) {
                category.setParentId(item.getParentId());
            }
            updated.add(categoryRepository.save(category));
        }
        return updated;
    }

    /**
     * 移动分类到新的父节点
     */
    @Transactional
    public Category moveCategory(CategoryMoveRequest request) {
        Category category = categoryRepository.findById(request.getCategoryId()).orElse(null);
        if (category == null) return null;

        // 防止循环引用：不能将分类移动到自身或其子节点下
        if (isDescendant(request.getCategoryId(), request.getNewParentId())) {
            throw new IllegalArgumentException("不能将分类移动到自身或其子分类下");
        }

        category.setParentId(request.getNewParentId());
        if (request.getNewSortOrder() != null) {
            category.setSortOrder(request.getNewSortOrder());
        }
        return categoryRepository.save(category);
    }

    /**
     * 检查 targetId 是否是 ancestorId 的后代
     */
    private boolean isDescendant(Long ancestorId, Long targetId) {
        if (targetId == null || targetId == 0) return false;
        if (targetId.equals(ancestorId)) return true;
        Category target = categoryRepository.findById(targetId).orElse(null);
        if (target == null || target.getParentId() == null || target.getParentId() == 0) return false;
        return isDescendant(ancestorId, target.getParentId());
    }

    // ==================== 分类-标签双向绑定与联动筛选 ====================

    /**
     * 绑定标签到分类
     */
    @Transactional
    public List<CategoryTagBinding> bindTags(CategoryTagBindingRequest request) {
        // 先清除现有绑定
        categoryTagBindingRepository.deleteByCategoryId(request.getCategoryId());

        List<CategoryTagBinding> bindings = new ArrayList<>();
        if (request.getTagIds() != null) {
            for (Long tagId : request.getTagIds()) {
                CategoryTagBinding binding = new CategoryTagBinding();
                binding.setCategoryId(request.getCategoryId());
                binding.setTagId(tagId);
                bindings.add(categoryTagBindingRepository.save(binding));
            }
        }
        return bindings;
    }

    /**
     * 获取分类绑定的标签列表
     */
    public List<TagBriefDTO> getBoundTags(Long categoryId) {
        List<CategoryTagBinding> bindings = categoryTagBindingRepository.findByCategoryId(categoryId);
        List<Long> tagIds = bindings.stream().map(CategoryTagBinding::getTagId).collect(Collectors.toList());
        if (tagIds.isEmpty()) return Collections.emptyList();
        return tagRepository.findByIdIn(tagIds).stream()
                .map(t -> new TagBriefDTO(t.getId(), t.getName(), t.getColor(), t.getArticleCount()))
                .collect(Collectors.toList());
    }

    /**
     * 根据标签反向查找绑定的分类（联动筛选）
     */
    public List<Category> getCategoriesByTag(Long tagId) {
        List<CategoryTagBinding> bindings = categoryTagBindingRepository.findByTagId(tagId);
        List<Long> categoryIds = bindings.stream().map(CategoryTagBinding::getCategoryId).collect(Collectors.toList());
        if (categoryIds.isEmpty()) return Collections.emptyList();
        return categoryRepository.findByIdIn(categoryIds);
    }

    /**
     * 联动筛选：根据分类获取该分类及其子分类下所有文章的相关标签
     */
    public List<TagBriefDTO> getRelatedTagsForCategory(Long categoryId) {
        // 收集该分类及所有子分类的ID
        Set<Long> allCategoryIds = collectDescendantIds(categoryId);
        allCategoryIds.add(categoryId);

        // 获取这些分类下的所有文章
        List<Article> articles = articleRepository.findByCategoryIdIn(new ArrayList<>(allCategoryIds));
        Set<Long> articleIds = articles.stream().map(Article::getId).collect(Collectors.toSet());

        // 获取这些文章的所有标签关联
        Set<Long> tagIds = new HashSet<>();
        for (Long articleId : articleIds) {
            List<ArticleTag> atList = articleTagRepository.findByArticleId(articleId);
            tagIds.addAll(atList.stream().map(ArticleTag::getTagId).collect(Collectors.toList()));
        }

        // 同时获取分类直接绑定的标签
        List<CategoryTagBinding> bindings = categoryTagBindingRepository
                .findByCategoryIdIn(new ArrayList<>(allCategoryIds));
        tagIds.addAll(bindings.stream().map(CategoryTagBinding::getTagId).collect(Collectors.toList()));

        if (tagIds.isEmpty()) return Collections.emptyList();
        return tagRepository.findByIdIn(new ArrayList<>(tagIds)).stream()
                .map(t -> new TagBriefDTO(t.getId(), t.getName(), t.getColor(), t.getArticleCount()))
                .collect(Collectors.toList());
    }

    /**
     * 收集某个分类的所有后代分类ID
     */
    private Set<Long> collectDescendantIds(Long categoryId) {
        Set<Long> result = new HashSet<>();
        List<Category> children = categoryRepository.findByParentIdOrderBySortOrderAsc(categoryId);
        for (Category child : children) {
            result.add(child.getId());
            result.addAll(collectDescendantIds(child.getId()));
        }
        return result;
    }

    // ==================== 分类有效性校验 ====================

    /**
     * 全面校验分类数据有效性
     */
    public CategoryValidationResult validateAll() {
        CategoryValidationResult result = new CategoryValidationResult();
        List<String> circularDetails = new ArrayList<>();
        List<Long> orphanNodeIds = new ArrayList<>();
        List<Long> invalidParentIds = new ArrayList<>();

        List<Category> all = categoryRepository.findAll();
        Set<Long> allIds = all.stream().map(Category::getId).collect(Collectors.toSet());

        // 检测每个分类的父节点有效性
        for (Category c : all) {
            if (c.getParentId() != null && c.getParentId() != 0) {
                if (!allIds.contains(c.getParentId())) {
                    invalidParentIds.add(c.getId());
                }
            }
        }

        // 检测循环引用
        for (Category c : all) {
            if (hasCircularReference(c.getId(), c.getParentId(), new HashSet<>())) {
                circularDetails.add("分类 [" + c.getName() + "] (ID:" + c.getId() + ") 存在循环引用");
            }
        }

        // 检测孤立节点（非根节点且父节点不存在的节点）
        for (Category c : all) {
            if (c.getParentId() != null && c.getParentId() != 0 && !allIds.contains(c.getParentId())) {
                orphanNodeIds.add(c.getId());
            }
        }

        // 检测空分类（没有文章的叶子分类）
        List<Long> emptyCategoryIds = new ArrayList<>();
        for (Category c : all) {
            if (!categoryRepository.existsByParentId(c.getId())) {
                // 叶子节点
                long articleCount = articleRepository.countByCategoryId(c.getId());
                if (articleCount == 0) {
                    emptyCategoryIds.add(c.getId());
                }
            }
        }

        result.setHasCircularReference(!circularDetails.isEmpty());
        result.setCircularDetails(circularDetails);
        result.setOrphanNodeIds(orphanNodeIds);
        result.setInvalidParentIds(invalidParentIds);
        result.setEmptyCategoryIds(emptyCategoryIds);
        result.setValid(circularDetails.isEmpty() && invalidParentIds.isEmpty());
        return result;
    }

    /**
     * 递归检测循环引用
     */
    private boolean hasCircularReference(Long startId, Long currentParentId, Set<Long> visited) {
        if (currentParentId == null || currentParentId == 0) return false;
        if (currentParentId.equals(startId)) return true;
        if (!visited.add(currentParentId)) return false;
        Category parent = categoryRepository.findById(currentParentId).orElse(null);
        if (parent == null) return false;
        return hasCircularReference(startId, parent.getParentId(), visited);
    }

    // ==================== 孤立节点清理 ====================

    /**
     * 清理孤立节点（将其父节点设为0，即提升为根节点）
     */
    @Transactional
    public int repairOrphanNodes() {
        List<Category> all = categoryRepository.findAll();
        Set<Long> allIds = all.stream().map(Category::getId).collect(Collectors.toSet());
        int repaired = 0;
        for (Category c : all) {
            if (c.getParentId() != null && c.getParentId() != 0 && !allIds.contains(c.getParentId())) {
                c.setParentId(0L);
                categoryRepository.save(c);
                repaired++;
            }
        }
        return repaired;
    }

    /**
     * 清理空分类（删除没有文章的叶子分类，可选）
     */
    @Transactional
    public Map<String, Object> cleanEmptyCategories(boolean dryRun) {
        List<Category> all = categoryRepository.findAll();
        List<Long> toDelete = new ArrayList<>();

        for (Category c : all) {
            if (!categoryRepository.existsByParentId(c.getId())) {
                long articleCount = articleRepository.countByCategoryId(c.getId());
                if (articleCount == 0) {
                    toDelete.add(c.getId());
                }
            }
        }

        if (!dryRun) {
            for (Long id : toDelete) {
                categoryTagBindingRepository.deleteByCategoryId(id);
                categoryRepository.deleteById(id);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("dryRun", dryRun);
        result.put("emptyCount", toDelete.size());
        result.put("emptyIds", toDelete);
        if (!dryRun) {
            result.put("deleted", true);
        }
        return result;
    }
}
