package org.vgstd.blogsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.vgstd.blogsystem.entity.ArticleTag;
import java.util.List;

@Repository
public interface ArticleTagRepository extends JpaRepository<ArticleTag, Long> {
    List<ArticleTag> findByArticleId(Long articleId);
    List<ArticleTag> findByArticleIdIn(List<Long> articleIds);

    /**
     * 使用 @Modifying + JPQL 直接执行 DELETE，避免 JPA 持久化上下文队列
     * 中 INSERT 先于 DELETE 执行导致的唯一约束冲突。
     */
    @Modifying
    @Query("DELETE FROM ArticleTag at WHERE at.articleId = :articleId")
    void deleteByArticleId(Long articleId);

    List<ArticleTag> findByTagId(Long tagId);
    int countByTagId(Long tagId);
}
