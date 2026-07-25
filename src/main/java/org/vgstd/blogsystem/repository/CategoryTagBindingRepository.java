package org.vgstd.blogsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.vgstd.blogsystem.entity.CategoryTagBinding;
import java.util.List;

/**
 * 分类-标签绑定数据访问层
 */
@Repository
public interface CategoryTagBindingRepository extends JpaRepository<CategoryTagBinding, Long> {
    List<CategoryTagBinding> findByCategoryId(Long categoryId);
    List<CategoryTagBinding> findByTagId(Long tagId);
    void deleteByCategoryId(Long categoryId);
    void deleteByTagId(Long tagId);
    void deleteByCategoryIdAndTagId(Long categoryId, Long tagId);
    boolean existsByCategoryIdAndTagId(Long categoryId, Long tagId);
    List<CategoryTagBinding> findByCategoryIdIn(List<Long> categoryIds);
}
