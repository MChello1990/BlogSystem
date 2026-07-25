package org.vgstd.blogsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.vgstd.blogsystem.entity.Tag;
import java.util.List;

@Repository
public interface TagRepository extends JpaRepository<Tag, Long> {
    boolean existsByName(String name);
    boolean existsByNameAndIdNot(String name, Long id);
    List<Tag> findByNameContaining(String name);
    List<Tag> findByGroupId(Long groupId);
    List<Tag> findByGroupIdIsNull();
    List<Tag> findByNameIn(List<String> names);
    List<Tag> findByIdIn(List<Long> ids);
    long countByGroupId(Long groupId);
}
