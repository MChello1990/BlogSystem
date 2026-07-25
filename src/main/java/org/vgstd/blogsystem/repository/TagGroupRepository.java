package org.vgstd.blogsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.vgstd.blogsystem.entity.TagGroup;
import java.util.List;

/**
 * 标签组数据访问层
 */
@Repository
public interface TagGroupRepository extends JpaRepository<TagGroup, Long> {
    List<TagGroup> findAllByOrderBySortOrderAsc();
    boolean existsByName(String name);
}
