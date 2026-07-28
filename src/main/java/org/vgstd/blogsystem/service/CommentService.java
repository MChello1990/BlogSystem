package org.vgstd.blogsystem.service;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vgstd.blogsystem.common.PageQuery;
import org.vgstd.blogsystem.entity.Article;
import org.vgstd.blogsystem.entity.Comment;
import org.vgstd.blogsystem.repository.ArticleRepository;
import org.vgstd.blogsystem.repository.CommentRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final ArticleRepository articleRepository;

    public CommentService(CommentRepository commentRepository, ArticleRepository articleRepository) {
        this.commentRepository = commentRepository;
        this.articleRepository = articleRepository;
    }

    public Map<String, Object> getPage(PageQuery req, Long articleId, String status) {
        Specification<Comment> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (articleId != null) {
                predicates.add(cb.equal(root.get("articleId"), articleId));
            }
            if (status != null && !status.isEmpty()) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            predicates.add(cb.isNull(root.get("parentId")));
            if (req.getKeyword() != null && !req.getKeyword().isEmpty()) {
                String kw = "%" + req.getKeyword() + "%";
                predicates.add(cb.or(
                    cb.like(root.get("content"), kw),
                    cb.like(root.get("username"), kw)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Pageable pageable = PageRequest.of(req.getPage() - 1, req.getSize(), Sort.by(Sort.Direction.DESC, "createTime"));
        Page<Comment> page = commentRepository.findAll(spec, pageable);

        List<Comment> comments = page.getContent();
        for (Comment comment : comments) {
            List<Comment> children = commentRepository.findByParentIdOrderByCreateTimeAsc(comment.getId());
            comment.setChildren(children);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("list", comments);
        result.put("total", page.getTotalElements());
        return result;
    }

    public Comment getById(Long id) {
        return commentRepository.findById(id).orElse(null);
    }

    @Transactional
    public Comment save(Comment comment) {
        if (comment.getCreateTime() == null) {
            comment.setCreateTime(java.time.LocalDateTime.now());
        }
        Comment saved = commentRepository.save(comment);
        // 同步文章评论数（只统计已通过的评论）
        syncArticleCommentCount(saved.getArticleId());
        return saved;
    }

    @Transactional
    public void updateStatus(Long id, String status) {
        commentRepository.findById(id).ifPresent(c -> {
            c.setStatus(status);
            commentRepository.save(c);
            // 状态变更后同步文章评论数
            syncArticleCommentCount(c.getArticleId());
        });
    }

    @Transactional
    public void batchUpdateStatus(List<Long> ids, String status) {
        Set<Long> articleIds = new HashSet<>();
        for (Long id : ids) {
            commentRepository.findById(id).ifPresent(c -> {
                c.setStatus(status);
                commentRepository.save(c);
                articleIds.add(c.getArticleId());
            });
        }
        // 批量同步文章评论数
        for (Long articleId : articleIds) {
            syncArticleCommentCount(articleId);
        }
    }

    @Transactional
    public void delete(Long id) {
        commentRepository.findById(id).ifPresent(c -> {
            // 同时删除所有子评论
            List<Comment> children = commentRepository.findByParentIdOrderByCreateTimeAsc(id);
            commentRepository.deleteAll(children);
            commentRepository.delete(c);
            syncArticleCommentCount(c.getArticleId());
        });
    }

    @Transactional
    public Map<String, Object> batchDelete(List<Long> ids) {
        Set<Long> articleIds = new HashSet<>();
        int deletedCount = 0;
        for (Long id : ids) {
            commentRepository.findById(id).ifPresent(c -> {
                articleIds.add(c.getArticleId());
            });
            // 删除子评论
            List<Comment> children = commentRepository.findByParentIdOrderByCreateTimeAsc(id);
            commentRepository.deleteAll(children);
            commentRepository.deleteById(id);
            deletedCount++;
        }
        for (Long articleId : articleIds) {
            syncArticleCommentCount(articleId);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("deletedCount", deletedCount);
        return result;
    }

    /**
     * 同步文章评论数（只统计APPROVED状态的评论数）
     */
    public void syncArticleCommentCount(Long articleId) {
        int count = commentRepository.countByArticleIdAndStatus(articleId, "APPROVED");
        articleRepository.findById(articleId).ifPresent(article -> {
            article.setCommentCount(count);
            articleRepository.save(article);
        });
    }

    /**
     * 获取评论统计数据
     */
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("total", commentRepository.count());
        stats.put("pending", commentRepository.countByStatus("PENDING"));
        stats.put("approved", commentRepository.countByStatus("APPROVED"));
        stats.put("rejected", commentRepository.countByStatus("REJECTED"));
        return stats;
    }

    /**
     * 获取最新评论
     */
    public List<Comment> getRecent(int limit) {
        return commentRepository.findTop10ByOrderByCreateTimeDesc()
                .stream().limit(limit).collect(Collectors.toList());
    }
}
