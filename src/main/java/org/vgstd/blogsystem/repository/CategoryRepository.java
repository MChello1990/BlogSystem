package org.vgstd.blogsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.vgstd.blogsystem.entity.Category;
import java.util.List;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findByParentIdOrderBySortOrderAsc(Long parentId);
    List<Category> findAllByOrderBySortOrderAsc();
    List<Category> findByIdIn(List<Long> ids);
    List<Category> findByParentIdIn(List<Long> parentIds);
    boolean existsByParentId(Long parentId);
    long countByParentId(Long parentId);
    List<Category> findByName(String name);
    boolean existsByNameAndParentId(String name, Long parentId);
}
