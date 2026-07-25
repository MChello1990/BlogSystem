package org.vgstd.blogsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import org.vgstd.blogsystem.entity.Article;
import java.util.List;

@Repository
public interface ArticleRepository extends JpaRepository<Article, Long>, JpaSpecificationExecutor<Article> {
    long countByCategoryId(Long categoryId);
    List<Article> findByCategoryId(Long categoryId);
    List<Article> findByCategoryIdIn(List<Long> categoryIds);
}
