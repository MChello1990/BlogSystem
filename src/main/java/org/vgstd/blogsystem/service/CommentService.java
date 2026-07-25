package org.vgstd.blogsystem.service;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.vgstd.blogsystem.common.PageQuery;
import org.vgstd.blogsystem.entity.Comment;
import org.vgstd.blogsystem.repository.CommentRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CommentService {

    private final CommentRepository commentRepository;

    public CommentService(CommentRepository commentRepository) {
        this.commentRepository = commentRepository;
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
                predicates.add(cb.like(root.get("content"), kw));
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

    public Comment save(Comment comment) {
        return commentRepository.save(comment);
    }

    public void updateStatus(Long id, String status) {
        commentRepository.findById(id).ifPresent(c -> {
            c.setStatus(status);
            commentRepository.save(c);
        });
    }

    public void batchUpdateStatus(List<Long> ids, String status) {
        for (Long id : ids) {
            updateStatus(id, status);
        }
    }

    public void delete(Long id) {
        commentRepository.deleteById(id);
    }
}
