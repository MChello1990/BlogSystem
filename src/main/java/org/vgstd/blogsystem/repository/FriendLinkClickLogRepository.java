package org.vgstd.blogsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.vgstd.blogsystem.entity.FriendLinkClickLog;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface FriendLinkClickLogRepository extends JpaRepository<FriendLinkClickLog, Long> {

    long countByLinkIdAndCreateTimeAfter(Long linkId, LocalDateTime since);

    long countByCreateTimeAfter(LocalDateTime since);

    List<FriendLinkClickLog> findTop20ByOrderByCreateTimeDesc();

    @Query("SELECT f.linkId, f.linkName, COUNT(f) as cnt FROM FriendLinkClickLog f " +
           "WHERE f.createTime >= :since GROUP BY f.linkId, f.linkName ORDER BY cnt DESC")
    List<Object[]> findTopClickedLinksSince(@Param("since") LocalDateTime since);

    @Query(value = "SELECT DATE(create_time) as click_date, COUNT(*) as cnt " +
           "FROM bs_friend_link_click_log " +
           "WHERE create_time >= :since " +
           "GROUP BY DATE(create_time) ORDER BY click_date ASC",
           nativeQuery = true)
    List<Object[]> countDailyClicksSince(@Param("since") LocalDateTime since);
}
