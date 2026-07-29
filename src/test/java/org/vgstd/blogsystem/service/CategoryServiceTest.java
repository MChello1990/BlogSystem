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
import org.vgstd.blogsystem.entity.Category;
import org.vgstd.blogsystem.repository.ArticleRepository;
import org.vgstd.blogsystem.repository.CategoryRepository;

import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryService 单元测试")
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ArticleRepository articleRepository;

    @InjectMocks
    private CategoryService categoryService;

    private Category rootCategory;
    private Category childCategory1;
    private Category childCategory2;

    @BeforeEach
    void setUp() {
        rootCategory = new Category();
        rootCategory.setId(1L);
        rootCategory.setName("技术文章");
        rootCategory.setParentId(0L);
        rootCategory.setSortOrder(1);
        rootCategory.setCreateTime(LocalDateTime.now());
        rootCategory.setChildren(new ArrayList<>());

        childCategory1 = new Category();
        childCategory1.setId(2L);
        childCategory1.setName("Java");
        childCategory1.setParentId(1L);
        childCategory1.setSortOrder(1);
        childCategory1.setCreateTime(LocalDateTime.now());

        childCategory2 = new Category();
        childCategory2.setId(3L);
        childCategory2.setName("Python");
        childCategory2.setParentId(1L);
        childCategory2.setSortOrder(2);
        childCategory2.setCreateTime(LocalDateTime.now());
    }

    // ==================== 树结构测试 ====================

    @Nested
    @DisplayName("分类树")
    class TreeTests {

        @Test
        @DisplayName("构建分类树 - 根节点聚合子节点")
        void testGetTree() {
            List<Category> all = Arrays.asList(rootCategory, childCategory1, childCategory2);
            when(categoryRepository.findAllByOrderBySortOrderAsc()).thenReturn(all);
            when(articleRepository.countByCategoryId(anyLong())).thenReturn(0L);

            List<Category> tree = categoryService.getTree();

            assertThat(tree).hasSize(1);
            assertThat(tree.get(0).getName()).isEqualTo("技术文章");
            assertThat(tree.get(0).getChildren()).hasSize(2);
            assertThat(tree.get(0).getChildren().get(0).getName()).isEqualTo("Java");
            assertThat(tree.get(0).getChildren().get(1).getName()).isEqualTo("Python");
        }

        @Test
        @DisplayName("构建分类树 - 无子节点")
        void testGetTree_NoChildren() {
            when(categoryRepository.findAllByOrderBySortOrderAsc())
                    .thenReturn(Collections.singletonList(rootCategory));
            when(articleRepository.countByCategoryId(anyLong())).thenReturn(0L);

            List<Category> tree = categoryService.getTree();

            assertThat(tree).hasSize(1);
            assertThat(tree.get(0).getChildren()).isEmpty();
        }

        @Test
        @DisplayName("构建分类树 - 空列表")
        void testGetTree_Empty() {
            when(categoryRepository.findAllByOrderBySortOrderAsc())
                    .thenReturn(Collections.emptyList());

            List<Category> tree = categoryService.getTree();

            assertThat(tree).isEmpty();
        }

        @Test
        @DisplayName("获取所有分类 - 含文章计数")
        void testGetAll() {
            List<Category> all = Arrays.asList(rootCategory, childCategory1);
            when(categoryRepository.findAllByOrderBySortOrderAsc()).thenReturn(all);
            when(articleRepository.countByCategoryId(1L)).thenReturn(5L);
            when(articleRepository.countByCategoryId(2L)).thenReturn(3L);

            List<Category> result = categoryService.getAll();

            assertThat(result).hasSize(2);
            assertThat(result.get(0).getArticleCount()).isEqualTo(5);
            assertThat(result.get(1).getArticleCount()).isEqualTo(3);
        }
    }

    // ==================== CRUD 测试 ====================

    @Nested
    @DisplayName("CRUD 操作")
    class CrudTests {

        @Test
        @DisplayName("根据ID查询 - 存在")
        void testGetById_Found() {
            when(categoryRepository.findById(1L)).thenReturn(Optional.of(rootCategory));

            Category result = categoryService.getById(1L);

            assertThat(result).isNotNull();
            assertThat(result.getName()).isEqualTo("技术文章");
        }

        @Test
        @DisplayName("根据ID查询 - 不存在")
        void testGetById_NotFound() {
            when(categoryRepository.findById(999L)).thenReturn(Optional.empty());

            Category result = categoryService.getById(999L);

            assertThat(result).isNull();
        }

        @Test
        @DisplayName("新增分类 - parentId为null时设为0")
        void testSave_NullParentId() {
            when(categoryRepository.save(any(Category.class))).thenReturn(rootCategory);

            Category input = new Category();
            input.setName("新分类");
            // parentId 为 null

            categoryService.save(input);

            ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
            verify(categoryRepository).save(captor.capture());
            assertThat(captor.getValue().getParentId()).isEqualTo(0L);
        }

        @Test
        @DisplayName("更新分类 - 成功")
        void testUpdate_Success() {
            when(categoryRepository.findById(1L)).thenReturn(Optional.of(rootCategory));
            when(categoryRepository.save(any(Category.class))).thenReturn(rootCategory);

            Category updateData = new Category();
            updateData.setId(1L);
            updateData.setName("更新后的分类");
            updateData.setParentId(0L);
            updateData.setSortOrder(5);

            Category result = categoryService.update(updateData);

            assertThat(result).isNotNull();
            verify(categoryRepository).save(any(Category.class));
        }

        @Test
        @DisplayName("更新分类 - 不存在")
        void testUpdate_NotFound() {
            when(categoryRepository.findById(999L)).thenReturn(Optional.empty());

            Category updateData = new Category();
            updateData.setId(999L);

            Category result = categoryService.update(updateData);

            assertThat(result).isNull();
            verify(categoryRepository, never()).save(any(Category.class));
        }

        @Test
        @DisplayName("删除分类")
        void testDelete() {
            doNothing().when(categoryRepository).deleteById(1L);

            categoryService.delete(1L);

            verify(categoryRepository).deleteById(1L);
        }
    }
}
