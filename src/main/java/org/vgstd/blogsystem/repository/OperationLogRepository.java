package org.vgstd.blogsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.vgstd.blogsystem.entity.OperationLog;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OperationLogRepository extends JpaRepository<OperationLog, Long>, JpaSpecificationExecutor<OperationLog> {

    long countByStatus(String status);

    @Query("SELECT o.module, COUNT(o) FROM OperationLog o GROUP BY o.module ORDER BY COUNT(o) DESC")
    List<Object[]> countByModuleGroup();

    @Query("SELECT o.action, COUNT(o) FROM OperationLog o GROUP BY o.action ORDER BY COUNT(o) DESC")
    List<Object[]> countByActionGroup();

    @Query("SELECT COUNT(o) FROM OperationLog o WHERE o.createTime >= :since")
    long countSince(@Param("since") LocalDateTime since);

    @Query("SELECT AVG(o.executionTime) FROM OperationLog o WHERE o.createTime >= :since")
    Double avgExecutionTimeSince(@Param("since") LocalDateTime since);

    @Transactional
    @Modifying
    @Query("DELETE FROM OperationLog o WHERE o.createTime < :before")
    int deleteByCreateTimeBefore(@Param("before") LocalDateTime before);
}
