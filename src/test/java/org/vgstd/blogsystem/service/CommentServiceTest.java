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
import org.springframework.data.jpa.domain.Specification;
import org.vgstd.blogsystem.common.PageQuery;
import org.vgstd.blogsystem.entity.*;
import org.vgstd.blogsystem.repository.*;

import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CommentService 单元测试")
class CommentServiceTest {

    @Mock
    private CommentRepository commentRepository;
    @Mock
    private ArticleRepository articleRepository;

    @InjectMocks
    private CommentService commentService;

    private Article testArticle;
    private Comment testComment;

    @BeforeEach
    void setUp() {
        testArticle = new Article();
        testArticle.setId(1L);
        testArticle.setTitle("测试文章");
        testArticle.setCommentCount(0);

        testComment = new Comment();
        testComment.setId(1L);
        testComment.setArticleId(1L);
        testComment.setParentId(null);  // 顶级评论
        testComment.setUserId(1L);
        testComment.setUsername("testuser");
        testComment.setContent("这是一条测试评论");
        testComment.setStatus("PENDING");
        testComment.setCreateTime(LocalDateTime.now());
    }

    // ==================== 分页查询测试 ====================

    @Nested
    @DisplayName("分页查询")
    class PageQueryTests {

        @Test
        @DisplayName("分页查询 - 按文章ID筛选")
        void testGetPage_ByArticleId() {
            PageQuery req = new PageQuery();
            req.setPage(1);
            req.setSize(10);

            List<Comment> comments = Collections.singletonList(testComment);
            Page<Comment> page = new PageImpl<>(comments,
                    PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createTime")), 1);

            when(commentRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
            when(commentRepository.findByParentIdOrderByCreateTimeAsc(1L))
                    .thenReturn(Collections.emptyList());

            Map<String, Object> result = commentService.getPage(req, 1L, null);

            assertThat(result).containsKeys("list", "total");
            assertThat(result.get("total")).isEqualTo(1L);
            assertThat((List<?>) result.get("list")).hasSize(1);
        }

        @Test
        @DisplayName("分页查询 - 按状态筛选")
        void testGetPage_ByStatus() {
            PageQuery req = new PageQuery();
            req.setPage(1);
            req.setSize(10);

            Page<Comment> page = new PageImpl<>(Collections.emptyList(),
                    PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createTime")), 0);

            when(commentRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

            Map<String, Object> result = commentService.getPage(req, null, "PENDING");

            assertThat(result.get("total")).isEqualTo(0L);
        }

        @Test
        @DisplayName("分页查询 - 带关键词搜索")
        void testGetPage_WithKeyword() {
            PageQuery req = new PageQuery();
            req.setPage(1);
            req.setSize(10);
            req.setKeyword("测试");

            Page<Comment> page = new PageImpl<>(Collections.singletonList(testComment),
                    PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createTime")), 1);

            when(commentRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
            when(commentRepository.findByParentIdOrderByCreateTimeAsc(1L))
                    .thenReturn(Collections.emptyList());

            Map<String, Object> result = commentService.getPage(req, null, null);

            assertThat(result.get("total")).isEqualTo(1L);
        }
    }

    // ==================== 创建评论测试 ====================

    @Nested
    @DisplayName("创建评论")
    class CreateCommentTests {

        @Test
        @DisplayName("创建评论 - 自动设置创建时间")
        void testSave_AutoSetCreateTime() {
            when(commentRepository.save(any(Comment.class))).thenReturn(testComment);
            when(commentRepository.countByArticleIdAndStatus(1L, "APPROVED")).thenReturn(1);
            when(articleRepository.findById(1L)).thenReturn(Optional.of(testArticle));
            when(articleRepository.save(any(Article.class))).thenReturn(testArticle);

            Comment input = new Comment();
            input.setArticleId(1L);
            input.setContent("新评论");
            // createTime 为 null

            Comment result = commentService.save(input);

            assertThat(result).isNotNull();
            ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
            verify(commentRepository).save(captor.capture());
            assertThat(captor.getValue().getCreateTime()).isNotNull();
        }

        @Test
        @DisplayName("创建评论 - 同步文章评论数")
        void testSave_SyncArticleCommentCount() {
            when(commentRepository.save(any(Comment.class))).thenReturn(testComment);
            when(commentRepository.countByArticleIdAndStatus(1L, "APPROVED")).thenReturn(3);
            when(articleRepository.findById(1L)).thenReturn(Optional.of(testArticle));
            when(articleRepository.save(any(Article.class))).thenReturn(testArticle);

            commentService.save(testComment);

            // 验证文章评论数被同步
            verify(articleRepository).save(any(Article.class));
        }
    }

    // ==================== 审核状态管理 ====================

    @Nested
    @DisplayName("审核状态管理")
    class StatusManagementTests {

        @Test
        @DisplayName("更新评论状态 - 通过审核")
        void testUpdateStatus_Approve() {
            when(commentRepository.findById(1L)).thenReturn(Optional.of(testComment));
            when(commentRepository.save(any(Comment.class))).thenReturn(testComment);
            when(commentRepository.countByArticleIdAndStatus(1L, "APPROVED")).thenReturn(1);
            when(articleRepository.findById(1L)).thenReturn(Optional.of(testArticle));
            when(articleRepository.save(any(Article.class))).thenReturn(testArticle);

            commentService.updateStatus(1L, "APPROVED");

            assertThat(testComment.getStatus()).isEqualTo("APPROVED");
            verify(commentRepository).save(testComment);
        }

        @Test
        @DisplayName("批量更新评论状态")
        void testBatchUpdateStatus() {
            Comment comment1 = new Comment();
            comment1.setId(1L);
            comment1.setArticleId(1L);
            comment1.setStatus("PENDING");

            Comment comment2 = new Comment();
            comment2.setId(2L);
            comment2.setArticleId(2L);
            comment2.setStatus("PENDING");

            when(commentRepository.findById(1L)).thenReturn(Optional.of(comment1));
            when(commentRepository.findById(2L)).thenReturn(Optional.of(comment2));
            when(commentRepository.save(any(Comment.class))).thenReturn(comment1, comment2);
            when(commentRepository.countByArticleIdAndStatus(anyLong(), eq("APPROVED"))).thenReturn(2);
            when(articleRepository.findById(anyLong())).thenReturn(Optional.of(testArticle));
            when(articleRepository.save(any(Article.class))).thenReturn(testArticle);

            commentService.batchUpdateStatus(Arrays.asList(1L, 2L), "APPROVED");

            assertThat(comment1.getStatus()).isEqualTo("APPROVED");
            assertThat(comment2.getStatus()).isEqualTo("APPROVED");
            verify(commentRepository, times(2)).save(any(Comment.class));
        }
    }

    // ==================== 删除评论测试 ====================

    @Nested
    @DisplayName("删除评论")
    class DeleteTests {

        @Test
        @DisplayName("删除评论 - 同时删除子评论")
        void testDelete_WithChildren() {
            Comment childComment = new Comment();
            childComment.setId(2L);
            childComment.setParentId(1L);

            when(commentRepository.findById(1L)).thenReturn(Optional.of(testComment));
            when(commentRepository.findByParentIdOrderByCreateTimeAsc(1L))
                    .thenReturn(Collections.singletonList(childComment));
            doNothing().when(commentRepository).deleteAll(anyList());
            doNothing().when(commentRepository).delete(any(Comment.class));
            when(commentRepository.countByArticleIdAndStatus(1L, "APPROVED")).thenReturn(0);
            when(articleRepository.findById(1L)).thenReturn(Optional.of(testArticle));
            when(articleRepository.save(any(Article.class))).thenReturn(testArticle);

            commentService.delete(1L);

            // 验证子评论和父评论都被删除
            verify(commentRepository).deleteAll(anyList());
            verify(commentRepository).delete(testComment);
        }

        @Test
        @DisplayName("批量删除评论")
        void testBatchDelete() {
            when(commentRepository.findById(anyLong())).thenReturn(Optional.of(testComment));
            when(commentRepository.findByParentIdOrderByCreateTimeAsc(anyLong()))
                    .thenReturn(Collections.emptyList());
            doNothing().when(commentRepository).deleteAll(anyList());
            doNothing().when(commentRepository).deleteById(anyLong());
            when(commentRepository.countByArticleIdAndStatus(anyLong(), eq("APPROVED"))).thenReturn(0);
            when(articleRepository.findById(anyLong())).thenReturn(Optional.of(testArticle));
            when(articleRepository.save(any(Article.class))).thenReturn(testArticle);

            Map<String, Object> result = commentService.batchDelete(Arrays.asList(1L, 2L, 3L));

            assertThat(result.get("deletedCount")).isEqualTo(3);
            verify(commentRepository, times(3)).deleteById(anyLong());
        }
    }

    // ==================== 评论统计测试 ====================

    @Nested
    @DisplayName("评论统计")
    class StatisticsTests {

        @Test
        @DisplayName("获取评论统计数据")
        void testGetStatistics() {
            when(commentRepository.count()).thenReturn(100L);
            when(commentRepository.countByStatus("PENDING")).thenReturn(30L);
            when(commentRepository.countByStatus("APPROVED")).thenReturn(65L);
            when(commentRepository.countByStatus("REJECTED")).thenReturn(5L);

            Map<String, Object> stats = commentService.getStatistics();

            assertThat(stats.get("total")).isEqualTo(100L);
            assertThat(stats.get("pending")).isEqualTo(30L);
            assertThat(stats.get("approved")).isEqualTo(65L);
            assertThat(stats.get("rejected")).isEqualTo(5L);
        }

        @Test
        @DisplayName("获取最新评论")
        void testGetRecent() {
            when(commentRepository.findTop10ByOrderByCreateTimeDesc())
                    .thenReturn(Collections.singletonList(testComment));

            List<Comment> recent = commentService.getRecent(5);

            assertThat(recent).hasSize(1);
        }

        @Test
        @DisplayName("同步文章评论数")
        void testSyncArticleCommentCount() {
            when(commentRepository.countByArticleIdAndStatus(1L, "APPROVED")).thenReturn(5);
            when(articleRepository.findById(1L)).thenReturn(Optional.of(testArticle));
            when(articleRepository.save(any(Article.class))).thenReturn(testArticle);

            commentService.syncArticleCommentCount(1L);

            ArgumentCaptor<Article> captor = ArgumentCaptor.forClass(Article.class);
            verify(articleRepository).save(captor.capture());
            assertThat(captor.getValue().getCommentCount()).isEqualTo(5);
        }
    }
}
