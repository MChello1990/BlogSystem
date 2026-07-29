package org.vgstd.blogsystem.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.vgstd.blogsystem.common.PageQuery;
import org.vgstd.blogsystem.entity.*;
import org.vgstd.blogsystem.repository.*;

import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FriendLinkService 单元测试")
class FriendLinkServiceTest {

    @Mock
    private FriendLinkRepository friendLinkRepository;
    @Mock
    private FriendLinkClickLogRepository clickLogRepository;

    @InjectMocks
    private FriendLinkService friendLinkService;

    private FriendLink testLink;

    @BeforeEach
    void setUp() {
        testLink = new FriendLink();
        testLink.setId(1L);
        testLink.setName("GitHub");
        testLink.setUrl("https://github.com");
        testLink.setLogo("logo.png");
        testLink.setDescription("代码托管平台");
        testLink.setSortOrder(1);
        testLink.setClickCount(0L);
        testLink.setStatus("ACTIVE");
        testLink.setCreateTime(LocalDateTime.now());
    }

    // ==================== 查询测试 ====================

    @Nested
    @DisplayName("查询功能")
    class QueryTests {

        @Test
        @DisplayName("分页查询 - 无关键词")
        void testGetPage_NoKeyword() {
            PageQuery req = new PageQuery();
            req.setPage(1);
            req.setSize(10);

            Page<FriendLink> page = new PageImpl<>(Collections.singletonList(testLink),
                    PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "sortOrder")), 1);

            when(friendLinkRepository.findAll(any(Pageable.class))).thenReturn(page);

            Map<String, Object> result = friendLinkService.getPage(req);

            assertThat(result.get("total")).isEqualTo(1L);
            assertThat((List<?>) result.get("list")).hasSize(1);
        }

        @Test
        @DisplayName("分页查询 - 带关键词")
        void testGetPage_WithKeyword() {
            PageQuery req = new PageQuery();
            req.setPage(1);
            req.setSize(10);
            req.setKeyword("GitHub");

            Page<FriendLink> page = new PageImpl<>(Collections.emptyList(),
                    PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "sortOrder")), 0);

            when(friendLinkRepository.findAll(any(Pageable.class))).thenReturn(page);
            when(friendLinkRepository.findByNameContainingOrDescriptionContaining("GitHub", "GitHub"))
                    .thenReturn(Collections.singletonList(testLink));

            Map<String, Object> result = friendLinkService.getPage(req);

            assertThat((List<?>) result.get("list")).hasSize(1);
        }

        @Test
        @DisplayName("获取所有活跃友链")
        void testGetActiveLinks() {
            when(friendLinkRepository.findByStatusOrderBySortOrderAsc("ACTIVE"))
                    .thenReturn(Collections.singletonList(testLink));

            List<FriendLink> result = friendLinkService.getActiveLinks();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getStatus()).isEqualTo("ACTIVE");
        }
    }

    // ==================== CRUD 测试 ====================

    @Nested
    @DisplayName("CRUD 操作")
    class CrudTests {

        @Test
        @DisplayName("新增友链 - 默认点击数为0")
        void testSave_DefaultClickCount() {
            when(friendLinkRepository.save(any(FriendLink.class))).thenReturn(testLink);

            FriendLink input = new FriendLink();
            input.setName("新友链");
            input.setUrl("https://example.com");
            // clickCount 为 null

            friendLinkService.save(input);

            ArgumentCaptor<FriendLink> captor = ArgumentCaptor.forClass(FriendLink.class);
            verify(friendLinkRepository).save(captor.capture());
            assertThat(captor.getValue().getClickCount()).isEqualTo(0L);
        }

        @Test
        @DisplayName("更新友链 - 成功")
        void testUpdate_Success() {
            when(friendLinkRepository.findById(1L)).thenReturn(Optional.of(testLink));
            when(friendLinkRepository.save(any(FriendLink.class))).thenReturn(testLink);

            FriendLink updateData = new FriendLink();
            updateData.setId(1L);
            updateData.setName("Updated GitHub");
            updateData.setUrl("https://github.com/new");
            updateData.setStatus("DISABLED");

            FriendLink result = friendLinkService.update(updateData);

            assertThat(result).isNotNull();
            verify(friendLinkRepository).save(any(FriendLink.class));
        }

        @Test
        @DisplayName("更新友链 - 不存在")
        void testUpdate_NotFound() {
            when(friendLinkRepository.findById(999L)).thenReturn(Optional.empty());

            FriendLink updateData = new FriendLink();
            updateData.setId(999L);

            FriendLink result = friendLinkService.update(updateData);

            assertThat(result).isNull();
        }

        @Test
        @DisplayName("删除友链")
        void testDelete() {
            doNothing().when(friendLinkRepository).deleteById(1L);

            friendLinkService.delete(1L);

            verify(friendLinkRepository).deleteById(1L);
        }
    }

    // ==================== 点击追踪测试 ====================

    @Nested
    @DisplayName("点击追踪")
    class ClickTrackingTests {

        @Test
        @DisplayName("点击并获取URL - 记录点击日志")
        void testClickAndGetUrl() {
            doNothing().when(friendLinkRepository).incrementClickCount(1L);
            when(friendLinkRepository.findById(1L)).thenReturn(Optional.of(testLink));
            when(friendLinkRepository.save(any(FriendLink.class))).thenReturn(testLink);
            when(clickLogRepository.save(any(FriendLinkClickLog.class))).thenReturn(new FriendLinkClickLog());

            String url = friendLinkService.clickAndGetUrl(1L, "127.0.0.1");

            assertThat(url).isEqualTo("https://github.com");
            verify(friendLinkRepository).incrementClickCount(1L);
            verify(clickLogRepository).save(any(FriendLinkClickLog.class));
        }

        @Test
        @DisplayName("点击并获取URL - 友链不存在")
        void testClickAndGetUrl_NotFound() {
            doNothing().when(friendLinkRepository).incrementClickCount(999L);
            when(friendLinkRepository.findById(999L)).thenReturn(Optional.empty());

            String url = friendLinkService.clickAndGetUrl(999L, "127.0.0.1");

            assertThat(url).isNull();
            verify(clickLogRepository, never()).save(any(FriendLinkClickLog.class));
        }
    }

    // ==================== 统计测试 ====================

    @Nested
    @DisplayName("统计功能")
    class StatisticsTests {

        @Test
        @DisplayName("获取统计信息")
        void testGetStatistics() {
            FriendLink disabledLink = new FriendLink();
            disabledLink.setId(2L);
            disabledLink.setName("Disabled");
            disabledLink.setStatus("DISABLED");
            disabledLink.setClickCount(5L);

            when(friendLinkRepository.findAll()).thenReturn(Arrays.asList(testLink, disabledLink));
            when(clickLogRepository.countByCreateTimeAfter(any(LocalDateTime.class))).thenReturn(10L, 50L, 200L);
            when(clickLogRepository.countDailyClicksSince(any(LocalDateTime.class)))
                    .thenReturn(Collections.emptyList());
            when(clickLogRepository.findTopClickedLinksSince(any(LocalDateTime.class)))
                    .thenReturn(Collections.emptyList());

            Map<String, Object> stats = friendLinkService.getStatistics();

            assertThat(stats.get("total")).isEqualTo(2);
            assertThat(stats.get("active")).isEqualTo(1L);
            assertThat(stats.get("disabled")).isEqualTo(1L);
            assertThat(stats.get("totalClicks")).isEqualTo(5L);
            assertThat(stats.get("todayClicks")).isEqualTo(10L);
            assertThat(stats.get("weekClicks")).isEqualTo(50L);
            assertThat(stats.get("monthClicks")).isEqualTo(200L);
        }

        @Test
        @DisplayName("获取最近点击日志")
        void testGetRecentClickLogs() {
            FriendLinkClickLog log = new FriendLinkClickLog();
            log.setId(1L);
            log.setLinkId(1L);
            log.setLinkName("GitHub");
            log.setIp("127.0.0.1");

            when(clickLogRepository.findTop20ByOrderByCreateTimeDesc())
                    .thenReturn(Collections.singletonList(log));

            List<FriendLinkClickLog> result = friendLinkService.getRecentClickLogs(5);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getLinkName()).isEqualTo("GitHub");
        }
    }
}
