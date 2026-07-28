package org.vgstd.blogsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.vgstd.blogsystem.entity.FriendLink;
import java.util.List;

@Repository
public interface FriendLinkRepository extends JpaRepository<FriendLink, Long> {
    List<FriendLink> findAllByOrderBySortOrderAsc();
    List<FriendLink> findByStatusOrderBySortOrderAsc(String status);
    List<FriendLink> findByNameContainingOrDescriptionContaining(String name, String description);

    @Modifying
    @Query("UPDATE FriendLink f SET f.clickCount = f.clickCount + 1 WHERE f.id = :id")
    void incrementClickCount(Long id);
}
