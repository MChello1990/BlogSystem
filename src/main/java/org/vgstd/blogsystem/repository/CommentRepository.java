package org.vgstd.blogsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import org.vgstd.blogsystem.entity.Comment;
import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long>, JpaSpecificationExecutor<Comment> {
    List<Comment> findByArticleIdAndParentIdIsNullOrderByCreateTimeDesc(Long articleId);
    List<Comment> findByParentIdOrderByCreateTimeAsc(Long parentId);
    List<Comment> findByArticleIdOrderByCreateTimeDesc(Long articleId);
    int countByArticleIdAndStatus(Long articleId, String status);
    long countByStatus(String status);
    long count();
    List<Comment> findTop10ByOrderByCreateTimeDesc();
    void deleteByArticleId(Long articleId);
    List<Comment> findByArticleId(Long articleId);
}
