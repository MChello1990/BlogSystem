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
        for (Article article : articles) {
            if (article.getCategoryId() != null) {
                categoryRepository.findById(article.getCategoryId())
                        .ifPresent(c -> article.setCategoryName(c.getName()));
            }
            List<ArticleTag> atList = articleTagRepository.findByArticleId(article.getId());
            List<Long> tagIds = atList.stream().map(ArticleTag::getTagId).collect(Collectors.toList());
            article.setTagIds(tagIds);
            article.setTags(tagRepository.findAllById(tagIds));
        }

        if (tagId != null) {
            List<ArticleTag> atList = articleTagRepository.findByTagId(tagId);
            Set<Long> articleIds = atList.stream().map(ArticleTag::getArticleId).collect(Collectors.toSet());
            articles = articles.stream().filter(a -> articleIds.contains(a.getId())).collect(Collectors.toList());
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
            for (Long tagId : tagIds) {
                ArticleTag at = new ArticleTag();
                at.setArticleId(articleId);
                at.setTagId(tagId);
                articleTagRepository.save(at);
                tagService.updateArticleCount(tagId);
            }
        }
    }

    public void delete(Long id) {
        articleRepository.deleteById(id);
        articleTagRepository.deleteByArticleId(id);
    }
}
