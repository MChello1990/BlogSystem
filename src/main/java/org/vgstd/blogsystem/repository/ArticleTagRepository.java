package org.vgstd.blogsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.vgstd.blogsystem.entity.ArticleTag;
import java.util.List;

@Repository
public interface ArticleTagRepository extends JpaRepository<ArticleTag, Long> {
    List<ArticleTag> findByArticleId(Long articleId);
    List<ArticleTag> findByArticleIdIn(List<Long> articleIds);
    void deleteByArticleId(Long articleId);
    List<ArticleTag> findByTagId(Long tagId);
    int countByTagId(Long tagId);
}
