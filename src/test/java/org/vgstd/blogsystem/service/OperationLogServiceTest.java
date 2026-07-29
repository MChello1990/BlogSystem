package org.vgstd.blogsystem.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.vgstd.blogsystem.common.PageQuery;
import org.vgstd.blogsystem.entity.OperationLog;
import org.vgstd.blogsystem.repository.OperationLogRepository;

import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OperationLogService 单元测试")
class OperationLogServiceTest {

    @Mock
    private OperationLogRepository operationLogRepository;

    @InjectMocks
    private OperationLogService operationLogService;

    private OperationLog testLog;

    @BeforeEach
    void setUp() {
        testLog = new OperationLog();
        testLog.setId(1L);
        testLog.setModule("文章管理");
        testLog.setAction("CREATE");
        testLog.setDescription("创建文章：测试文章");
        testLog.setOperatorId(1L);
        testLog.setOperatorName("admin");
        testLog.setIp("127.0.0.1");
        testLog.setRequestMethod("POST");
        testLog.setRequestUrl("/api/article");
        testLog.setMethodName("ArticleController.create");
        testLog.setExecutionTime(150L);
        testLog.setStatus("SUCCESS");
        testLog.setCreateTime(LocalDateTime.now());
    }

    // ==================== 保存测试 ====================

    @Test
    @DisplayName("保存操作日志")
    void testSave() {
        when(operationLogRepository.save(any(OperationLog.class))).thenReturn(testLog);

        operationLogService.save(testLog);

        verify(operationLogRepository).save(testLog);
    }

    // ==================== 查询测试 ====================

    @Nested
    @DisplayName("分页查询")
    class PageQueryTests {

        @Test
        @DisplayName("分页查询 - 无筛选条件")
        void testGetPage_NoFilter() {
            PageQuery req = new PageQuery();
            req.setPage(1);
            req.setSize(10);

            List<OperationLog> logs = Collections.singletonList(testLog);
            Page<OperationLog> page = new PageImpl<>(logs,
                    PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createTime")), 1);

            when(operationLogRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(page);

            Map<String, Object> result = operationLogService.getPage(req, null, null, null, null);

            assertThat(result.get("total")).isEqualTo(1L);
            assertThat((List<?>) result.get("list")).hasSize(1);
        }

        @Test
        @DisplayName("分页查询 - 按模块筛选")
        void testGetPage_ByModule() {
            PageQuery req = new PageQuery();
            req.setPage(1);
            req.setSize(10);

            Page<OperationLog> page = new PageImpl<>(Collections.singletonList(testLog),
                    PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createTime")), 1);

            when(operationLogRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(page);

            Map<String, Object> result = operationLogService.getPage(req, "文章管理", null, null, null);

            assertThat(result.get("total")).isEqualTo(1L);
        }

        @Test
        @DisplayName("分页查询 - 按日期范围筛选")
        void testGetPage_ByDateRange() {
            PageQuery req = new PageQuery();
            req.setPage(1);
            req.setSize(10);

            Page<OperationLog> page = new PageImpl<>(Collections.emptyList(),
                    PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createTime")), 0);

            when(operationLogRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(page);

            Map<String, Object> result = operationLogService.getPage(
                    req, null, null, "2024-01-01", "2024-12-31");

            assertThat(result.get("total")).isEqualTo(0L);
        }

        @Test
        @DisplayName("分页查询 - 按操作类型筛选")
        void testGetPage_ByAction() {
            PageQuery req = new PageQuery();
            req.setPage(1);
            req.setSize(10);

            Page<OperationLog> page = new PageImpl<>(Collections.singletonList(testLog),
                    PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createTime")), 1);

            when(operationLogRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(page);

            Map<String, Object> result = operationLogService.getPage(req, null, "CREATE", null, null);

            assertThat(result.get("total")).isEqualTo(1L);
        }

        @Test
        @DisplayName("分页查询 - 按关键词搜索")
        void testGetPage_ByKeyword() {
            PageQuery req = new PageQuery();
            req.setPage(1);
            req.setSize(10);
            req.setKeyword("测试");

            Page<OperationLog> page = new PageImpl<>(Collections.singletonList(testLog),
                    PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createTime")), 1);

            when(operationLogRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(page);

            Map<String, Object> result = operationLogService.getPage(req, null, null, null, null);

            assertThat(result.get("total")).isEqualTo(1L);
        }
    }

    // ==================== 统计测试 ====================

    @Nested
    @DisplayName("统计功能")
    class StatisticsTests {

        @Test
        @DisplayName("获取操作日志统计")
        void testGetStatistics() {
            when(operationLogRepository.count()).thenReturn(1000L);
            when(operationLogRepository.countByStatus("SUCCESS")).thenReturn(950L);
            when(operationLogRepository.countByStatus("FAIL")).thenReturn(50L);

            // 模块统计
            List<Object[]> moduleStats = Arrays.asList(
                    new Object[]{"文章管理", 300L},
                    new Object[]{"用户管理", 200L}
            );
            when(operationLogRepository.countByModuleGroup()).thenReturn(moduleStats);

            // 操作类型统计
            List<Object[]> actionStats = Arrays.asList(
                    new Object[]{"CREATE", 350L},
                    new Object[]{"UPDATE", 300L},
                    new Object[]{"DELETE", 200L}
            );
            when(operationLogRepository.countByActionGroup()).thenReturn(actionStats);

            when(operationLogRepository.countSince(any(LocalDateTime.class))).thenReturn(50L, 200L);
            when(operationLogRepository.avgExecutionTimeSince(any(LocalDateTime.class)))
                    .thenReturn(125.5);

            Map<String, Object> stats = operationLogService.getStatistics();

            assertThat(stats.get("total")).isEqualTo(1000L);
            assertThat(stats.get("successCount")).isEqualTo(950L);
            assertThat(stats.get("failCount")).isEqualTo(50L);
            assertThat(stats.get("todayCount")).isEqualTo(50L);
            assertThat(stats.get("weekCount")).isEqualTo(200L);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> moduleList = (List<Map<String, Object>>) stats.get("moduleStats");
            assertThat(moduleList).hasSize(2);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> actionList = (List<Map<String, Object>>) stats.get("actionStats");
            assertThat(actionList).hasSize(3);
        }
    }

    // ==================== 清理日志测试 ====================

    @Test
    @DisplayName("清理旧日志")
    void testCleanOldLogs() {
        when(operationLogRepository.deleteByCreateTimeBefore(any(LocalDateTime.class))).thenReturn(100);

        int deleted = operationLogService.cleanOldLogs(30);

        assertThat(deleted).isEqualTo(100);
        verify(operationLogRepository).deleteByCreateTimeBefore(any(LocalDateTime.class));
    }

    // ==================== CSV导出测试 ====================

    @Nested
    @DisplayName("CSV 导出")
    class CsvExportTests {

        @Test
        @DisplayName("导出CSV - 包含BOM头")
        void testExportCsv_HasBom() {
            List<OperationLog> logs = Collections.singletonList(testLog);
            Page<OperationLog> page = new PageImpl<>(logs,
                    PageRequest.of(0, 10000, Sort.by(Sort.Direction.DESC, "createTime")), 1);

            when(operationLogRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(page);

            String csv = operationLogService.exportCsv("文章管理", null, null);

            assertThat(csv).isNotNull();
            assertThat(csv).startsWith("\uFEFF"); // BOM
            assertThat(csv).contains("ID,模块,操作,描述,操作人,IP");
            assertThat(csv).contains("文章管理");
            assertThat(csv).contains("CREATE");
        }

        @Test
        @DisplayName("导出CSV - 空列表")
        void testExportCsv_Empty() {
            Page<OperationLog> page = new PageImpl<>(Collections.emptyList(),
                    PageRequest.of(0, 10000, Sort.by(Sort.Direction.DESC, "createTime")), 0);

            when(operationLogRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(page);

            String csv = operationLogService.exportCsv(null, null, null);

            // 应该只有BOM和表头
            assertThat(csv).startsWith("\uFEFF");
            assertThat(csv.trim()).endsWith("时间");
        }
    }
}
