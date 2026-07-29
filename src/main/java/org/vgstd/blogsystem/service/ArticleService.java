package org.vgstd.blogsystem.service;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vgstd.blogsystem.common.PageQuery;
import org.vgstd.blogsystem.entity.*;
import org.vgstd.blogsystem.repository.*;
import jakarta.persistence.criteria.Predicate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ArticleService {

    private final ArticleRepository articleRepository;
    private final ArticleTagRepository articleTagRepository;
    private final TagRepository tagRepository;
    private final CategoryRepository categoryRepository;
    private final TagService tagService;

    public ArticleService(ArticleRepository articleRepository, ArticleTagRepository articleTagRepository,
                          TagRepository tagRepository, CategoryRepository categoryRepository, TagService tagService) {
        this.articleRepository = articleRepository;
        this.articleTagRepository = articleTagRepository;
        this.tagRepository = tagRepository;
        this.categoryRepository = categoryRepository;
        this.tagService = tagService;
    }

    public Map<String, Object> getPage(PageQuery req, Long categoryId, String status, Long tagId) {
        Specification<Article> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (req.getKeyword() != null && !req.getKeyword().isEmpty()) {
                String kw = "%" + req.getKeyword() + "%";
                predicates.add(cb.or(
                        cb.like(root.get("title"), kw),
                        cb.like(root.get("summary"), kw)
                ));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("categoryId"), categoryId));
            }
            if (status != null && !status.isEmpty()) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Pageable pageable = PageRequest.of(req.getPage() - 1, req.getSize(), Sort.by(Sort.Direction.DESC, "isTop", "createTime"));
        Page<Article> page = articleRepository.findAll(spec, pageable);

        List<Article> articles = page.getContent();

        // 批量加载分类名称（消除 N+1 查询）
        Set<Long> categoryIds = articles.stream()
                .map(Article::getCategoryId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> categoryNameMap = new HashMap<>();
        if (!categoryIds.isEmpty()) {
            categoryRepository.findAllById(categoryIds)
                    .forEach(c -> categoryNameMap.put(c.getId(), c.getName()));
        }

        // 批量加载文章标签关联（消除 N+1 查询）
        List<Long> articleIds = articles.stream().map(Article::getId).collect(Collectors.toList());
        List<ArticleTag> allArticleTags = articleTagRepository.findByArticleIdIn(articleIds);
        Map<Long, List<ArticleTag>> articleTagMap = allArticleTags.stream()
                .collect(Collectors.groupingBy(ArticleTag::getArticleId));

        // 批量加载标签
        Set<Long> allTagIds = allArticleTags.stream().map(ArticleTag::getTagId).collect(Collectors.toSet());
        Map<Long, Tag> tagMap = new HashMap<>();
        if (!allTagIds.isEmpty()) {
            tagRepository.findAllById(allTagIds).forEach(t -> tagMap.put(t.getId(), t));
        }

        // 填充各文章的分类名和标签
        for (Article article : articles) {
            if (article.getCategoryId() != null) {
                article.setCategoryName(categoryNameMap.getOrDefault(article.getCategoryId(), null));
            }
            List<ArticleTag> atList = articleTagMap.getOrDefault(article.getId(), Collections.emptyList());
            List<Long> tagIds = atList.stream().map(ArticleTag::getTagId).collect(Collectors.toList());
            article.setTagIds(tagIds);
            List<Tag> tags = tagIds.stream().map(tagMap::get).filter(Objects::nonNull).collect(Collectors.toList());
            article.setTags(tags);
        }

        if (tagId != null) {
            List<ArticleTag> atList = articleTagRepository.findByTagId(tagId);
            Set<Long> matchedArticleIds = atList.stream().map(ArticleTag::getArticleId).collect(Collectors.toSet());
            articles = articles.stream().filter(a -> matchedArticleIds.contains(a.getId())).collect(Collectors.toList());
        }

        Map<String, Object> result = new HashMap<>();
        result.put("list", articles);
        result.put("total", page.getTotalElements());
        return result;
    }

    public Article getById(Long id) {
        Article article = articleRepository.findById(id).orElse(null);
        if (article != null) {
            if (article.getCategoryId() != null) {
                categoryRepository.findById(article.getCategoryId())
                        .ifPresent(c -> article.setCategoryName(c.getName()));
            }
            List<ArticleTag> atList = articleTagRepository.findByArticleId(article.getId());
            List<Long> tagIds = atList.stream().map(ArticleTag::getTagId).collect(Collectors.toList());
            article.setTagIds(tagIds);
        }
        return article;
    }

    @Transactional
    public Article save(Article article) {
        article.setViewCount(0);
        article.setCommentCount(0);
        if (article.getStatus() == null) article.setStatus("DRAFT");
        Article saved = articleRepository.save(article);
        saveArticleTags(saved.getId(), article.getTagIds());
        return getById(saved.getId());
    }

    @Transactional
    public Article update(Article article) {
        Article existing = articleRepository.findById(article.getId()).orElse(null);
        if (existing == null) return null;
        existing.setTitle(article.getTitle());
        existing.setContent(article.getContent());
        existing.setSummary(article.getSummary());
        existing.setCoverImage(article.getCoverImage());
        existing.setCategoryId(article.getCategoryId());
        existing.setStatus(article.getStatus());
        existing.setIsTop(article.getIsTop() != null && article.getIsTop());
        Article saved = articleRepository.save(existing);
        saveArticleTags(saved.getId(), article.getTagIds());
        return getById(saved.getId());
    }

    @Transactional
    public void incrementViewCount(Long id) {
        articleRepository.findById(id).ifPresent(article -> {
            article.setViewCount(article.getViewCount() + 1);
            articleRepository.save(article);
        });
    }

    private void saveArticleTags(Long articleId, List<Long> tagIds) {
        articleTagRepository.deleteByArticleId(articleId);
        if (tagIds != null) {
            // 去重，避免重复 tagId 触发数据库唯一约束 uk_article_tag
            List<Long> distinctTagIds = new ArrayList<>(new LinkedHashSet<>(tagIds));
            for (Long tagId : distinctTagIds) {
                ArticleTag at = new ArticleTag();
                at.setArticleId(articleId);
                at.setTagId(tagId);
                articleTagRepository.save(at);
                tagService.updateArticleCount(tagId);
            }
        }
    }

    @Transactional
    public void delete(Long id) {
        articleRepository.deleteById(id);
        articleTagRepository.deleteByArticleId(id);
    }
}
