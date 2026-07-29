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
@DisplayName("ArticleService 单元测试")
class ArticleServiceTest {

    @Mock
    private ArticleRepository articleRepository;
    @Mock
    private ArticleTagRepository articleTagRepository;
    @Mock
    private TagRepository tagRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private TagService tagService;

    @InjectMocks
    private ArticleService articleService;

    private Article testArticle;
    private Category testCategory;
    private Tag testTag;

    @BeforeEach
    void setUp() {
        testArticle = new Article();
        testArticle.setId(1L);
        testArticle.setTitle("测试文章");
        testArticle.setContent("文章内容");
        testArticle.setSummary("文章摘要");
        testArticle.setCategoryId(1L);
        testArticle.setAuthorId(1L);
        testArticle.setAuthorName("admin");
        testArticle.setStatus("DRAFT");
        testArticle.setViewCount(0);
        testArticle.setCommentCount(0);
        testArticle.setIsTop(false);
        testArticle.setCreateTime(LocalDateTime.now());
        testArticle.setUpdateTime(LocalDateTime.now());

        testCategory = new Category();
        testCategory.setId(1L);
        testCategory.setName("技术文章");

        testTag = new Tag();
        testTag.setId(1L);
        testTag.setName("Java");
        testTag.setArticleCount(0);
    }

    // ==================== 查询测试 ====================

    @Nested
    @DisplayName("查询功能")
    class QueryTests {

        @Test
        @DisplayName("根据ID查询 - 存在")
        void testGetById_Found() {
            when(articleRepository.findById(1L)).thenReturn(Optional.of(testArticle));
            when(categoryRepository.findById(1L)).thenReturn(Optional.of(testCategory));
            when(articleTagRepository.findByArticleId(1L)).thenReturn(Collections.emptyList());

            Article result = articleService.getById(1L);

            assertThat(result).isNotNull();
            assertThat(result.getTitle()).isEqualTo("测试文章");
            assertThat(result.getCategoryName()).isEqualTo("技术文章");
        }

        @Test
        @DisplayName("根据ID查询 - 不存在")
        void testGetById_NotFound() {
            when(articleRepository.findById(999L)).thenReturn(Optional.empty());

            Article result = articleService.getById(999L);

            assertThat(result).isNull();
        }

        @Test
        @DisplayName("分页查询 - 无筛选条件")
        void testGetPage_NoFilter() {
            PageQuery req = new PageQuery();
            req.setPage(1);
            req.setSize(10);

            List<Article> articles = Collections.singletonList(testArticle);
            Page<Article> page = new PageImpl<>(articles, PageRequest.of(0, 10,
                    Sort.by(Sort.Direction.DESC, "isTop", "createTime")), 1);

            when(articleRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
            when(articleTagRepository.findByArticleIdIn(anyList())).thenReturn(Collections.emptyList());

            Map<String, Object> result = articleService.getPage(req, null, null, null);

            assertThat(result).containsKeys("list", "total");
            assertThat(result.get("total")).isEqualTo(1L);
            assertThat((List<?>) result.get("list")).hasSize(1);
        }

        @Test
        @DisplayName("分页查询 - 按分类筛选")
        void testGetPage_ByCategory() {
            PageQuery req = new PageQuery();
            req.setPage(1);
            req.setSize(10);

            List<Article> articles = Collections.singletonList(testArticle);
            Page<Article> page = new PageImpl<>(articles, PageRequest.of(0, 10,
                    Sort.by(Sort.Direction.DESC, "isTop", "createTime")), 1);

            when(articleRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
            when(articleTagRepository.findByArticleIdIn(anyList())).thenReturn(Collections.emptyList());
            when(categoryRepository.findAllById(anySet())).thenReturn(Collections.singletonList(testCategory));

            Map<String, Object> result = articleService.getPage(req, 1L, null, null);

            assertThat(result.get("total")).isEqualTo(1L);
        }

        @Test
        @DisplayName("分页查询 - 按标签筛选")
        void testGetPage_ByTag() {
            PageQuery req = new PageQuery();
            req.setPage(1);
            req.setSize(10);

            ArticleTag at = new ArticleTag();
            at.setArticleId(1L);
            at.setTagId(1L);

            List<Article> articles = Collections.singletonList(testArticle);
            Page<Article> page = new PageImpl<>(articles, PageRequest.of(0, 10,
                    Sort.by(Sort.Direction.DESC, "isTop", "createTime")), 1);

            when(articleRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
            when(articleTagRepository.findByArticleIdIn(anyList())).thenReturn(Collections.singletonList(at));
            when(articleTagRepository.findByTagId(1L)).thenReturn(Collections.singletonList(at));
            when(tagRepository.findAllById(anySet())).thenReturn(Collections.singletonList(testTag));

            Map<String, Object> result = articleService.getPage(req, null, null, 1L);

            assertThat(result).containsKeys("list", "total");
        }
    }

    // ==================== 创建测试 ====================

    @Nested
    @DisplayName("创建文章")
    class CreateTests {

        @Test
        @DisplayName("创建文章 - 默认草稿状态")
        void testSave_Defaults() {
            when(articleRepository.save(any(Article.class))).thenAnswer(inv -> {
                Article a = inv.getArgument(0);
                a.setId(1L);
                return a;
            });
            when(articleRepository.findById(1L)).thenReturn(Optional.of(testArticle));
            when(categoryRepository.findById(anyLong())).thenReturn(Optional.of(testCategory));
            when(articleTagRepository.findByArticleId(anyLong())).thenReturn(Collections.emptyList());

            Article input = new Article();
            input.setTitle("新文章");
            input.setContent("内容");

            Article result = articleService.save(input);

            assertThat(result).isNotNull();
            ArgumentCaptor<Article> captor = ArgumentCaptor.forClass(Article.class);
            verify(articleRepository, atLeastOnce()).save(captor.capture());

            Article savedArticle = captor.getAllValues().stream()
                    .filter(a -> a.getStatus() != null)
                    .findFirst().orElse(null);
            assertThat(savedArticle).isNotNull();
            assertThat(savedArticle.getStatus()).isEqualTo("DRAFT");
            assertThat(savedArticle.getViewCount()).isEqualTo(0);
            assertThat(savedArticle.getCommentCount()).isEqualTo(0);
        }

        @Test
        @DisplayName("创建文章 - 带标签")
        void testSave_WithTags() {
            when(articleRepository.save(any(Article.class))).thenAnswer(inv -> {
                Article a = inv.getArgument(0);
                a.setId(1L);
                return a;
            });
            when(articleRepository.findById(1L)).thenReturn(Optional.of(testArticle));
            when(categoryRepository.findById(anyLong())).thenReturn(Optional.of(testCategory));
            when(articleTagRepository.findByArticleId(anyLong())).thenReturn(Collections.emptyList());

            Article input = new Article();
            input.setTitle("带标签的文章");
            input.setContent("内容");
            input.setTagIds(Arrays.asList(1L, 2L));

            articleService.save(input);

            // 验证标签关联被保存（调用2次，因为2个标签）
            verify(articleTagRepository, atLeast(2)).save(any(ArticleTag.class));
            verify(tagService, times(2)).updateArticleCount(anyLong());
        }
    }

    // ==================== 更新测试 ====================

    @Nested
    @DisplayName("更新文章")
    class UpdateTests {

        @Test
        @DisplayName("更新文章 - 成功")
        void testUpdate_Success() {
            when(articleRepository.findById(1L)).thenReturn(Optional.of(testArticle));
            when(articleRepository.save(any(Article.class))).thenReturn(testArticle);
            when(categoryRepository.findById(1L)).thenReturn(Optional.of(testCategory));
            when(articleTagRepository.findByArticleId(anyLong())).thenReturn(Collections.emptyList());

            Article updateData = new Article();
            updateData.setId(1L);
            updateData.setTitle("更新后的标题");
            updateData.setContent("更新后的内容");
            updateData.setSummary("更新后的摘要");
            updateData.setCategoryId(1L);
            updateData.setStatus("PUBLISHED");

            Article result = articleService.update(updateData);

            assertThat(result).isNotNull();
            ArgumentCaptor<Article> captor = ArgumentCaptor.forClass(Article.class);
            verify(articleRepository, atLeastOnce()).save(captor.capture());
            Article savedArticle = captor.getAllValues().stream()
                    .filter(a -> a.getStatus() != null)
                    .findFirst().orElse(null);
            assertThat(savedArticle).isNotNull();
            assertThat(savedArticle.getTitle()).isEqualTo("更新后的标题");
            assertThat(savedArticle.getContent()).isEqualTo("更新后的内容");
        }

        @Test
        @DisplayName("更新文章 - 文章不存在")
        void testUpdate_NotFound() {
            when(articleRepository.findById(999L)).thenReturn(Optional.empty());

            Article updateData = new Article();
            updateData.setId(999L);

            Article result = articleService.update(updateData);

            assertThat(result).isNull();
            verify(articleRepository, never()).save(any(Article.class));
        }

        @Test
        @DisplayName("更新文章 - 设置置顶")
        void testUpdate_SetTop() {
            when(articleRepository.findById(1L)).thenReturn(Optional.of(testArticle));
            when(articleRepository.save(any(Article.class))).thenReturn(testArticle);
            when(articleTagRepository.findByArticleId(anyLong())).thenReturn(Collections.emptyList());

            Article updateData = new Article();
            updateData.setId(1L);
            updateData.setCategoryId(1L);
            updateData.setIsTop(true);

            articleService.update(updateData);

            ArgumentCaptor<Article> captor = ArgumentCaptor.forClass(Article.class);
            verify(articleRepository, atLeastOnce()).save(captor.capture());
            Article savedArticle = captor.getAllValues().stream()
                    .filter(a -> a.getIsTop() != null && a.getIsTop())
                    .findFirst().orElse(null);
            assertThat(savedArticle).isNotNull();
            assertThat(savedArticle.getIsTop()).isTrue();
        }
    }

    // ==================== 删除测试 ====================

    @Test
    @DisplayName("删除文章 - 同时删除标签关联")
    void testDelete() {
        doNothing().when(articleRepository).deleteById(1L);

        articleService.delete(1L);

        verify(articleRepository).deleteById(1L);
        verify(articleTagRepository).deleteByArticleId(1L);
    }

    // ==================== 浏览次数测试 ====================

    @Test
    @DisplayName("增加浏览次数")
    void testIncrementViewCount() {
        testArticle.setViewCount(5);
        when(articleRepository.findById(1L)).thenReturn(Optional.of(testArticle));
        when(articleRepository.save(any(Article.class))).thenReturn(testArticle);

        articleService.incrementViewCount(1L);

        ArgumentCaptor<Article> captor = ArgumentCaptor.forClass(Article.class);
        verify(articleRepository).save(captor.capture());
        assertThat(captor.getValue().getViewCount()).isEqualTo(6);
    }
}
