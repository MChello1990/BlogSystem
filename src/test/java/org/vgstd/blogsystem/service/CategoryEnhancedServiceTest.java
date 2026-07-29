package org.vgstd.blogsystem.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.vgstd.blogsystem.dto.*;
import org.vgstd.blogsystem.entity.*;
import org.vgstd.blogsystem.repository.*;

import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryEnhancedService 单元测试")
class CategoryEnhancedServiceTest {

    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private CategoryTagBindingRepository categoryTagBindingRepository;
    @Mock
    private TagRepository tagRepository;
    @Mock
    private ArticleRepository articleRepository;
    @Mock
    private ArticleTagRepository articleTagRepository;

    @InjectMocks
    private CategoryEnhancedService categoryEnhancedService;

    private Category rootCategory;
    private Category childCategory;
    private Category grandchildCategory;

    @BeforeEach
    void setUp() {
        rootCategory = new Category();
        rootCategory.setId(1L);
        rootCategory.setName("技术文章");
        rootCategory.setParentId(0L);
        rootCategory.setSortOrder(1);
        rootCategory.setCreateTime(LocalDateTime.now());

        childCategory = new Category();
        childCategory.setId(2L);
        childCategory.setName("Java");
        childCategory.setParentId(1L);
        childCategory.setSortOrder(1);
        childCategory.setCreateTime(LocalDateTime.now());

        grandchildCategory = new Category();
        grandchildCategory.setId(3L);
        grandchildCategory.setName("Spring Boot");
        grandchildCategory.setParentId(2L);
        grandchildCategory.setSortOrder(1);
        grandchildCategory.setCreateTime(LocalDateTime.now());
    }

    // ==================== 增强版树结构测试 ====================

    @Nested
    @DisplayName("增强版树结构")
    class EnhancedTreeTests {

        @Test
        @DisplayName("获取增强版树 - 含文章计数和绑定标签")
        void testGetEnhancedTree() {
            when(categoryRepository.findAllByOrderBySortOrderAsc())
                    .thenReturn(Collections.singletonList(rootCategory));
            when(categoryTagBindingRepository.findAll()).thenReturn(Collections.emptyList());
            when(tagRepository.findAll()).thenReturn(Collections.emptyList());
            when(articleRepository.countByCategoryId(1L)).thenReturn(5L);

            List<CategoryTreeNode> tree = categoryEnhancedService.getEnhancedTree();

            assertThat(tree).hasSize(1);
            assertThat(tree.get(0).getName()).isEqualTo("技术文章");
            assertThat(tree.get(0).getArticleCount()).isEqualTo(5);
            assertThat(tree.get(0).getDepth()).isEqualTo(0);
        }

        @Test
        @DisplayName("获取增强版树 - 多级嵌套")
        void testGetEnhancedTree_MultiLevel() {
            List<Category> all = Arrays.asList(rootCategory, childCategory, grandchildCategory);
            when(categoryRepository.findAllByOrderBySortOrderAsc()).thenReturn(all);
            when(categoryTagBindingRepository.findAll()).thenReturn(Collections.emptyList());
            when(tagRepository.findAll()).thenReturn(Collections.emptyList());
            when(articleRepository.countByCategoryId(anyLong())).thenReturn(0L);

            List<CategoryTreeNode> tree = categoryEnhancedService.getEnhancedTree();

            assertThat(tree).hasSize(1);
            assertThat(tree.get(0).getChildren()).hasSize(1);
            assertThat(tree.get(0).getChildren().get(0).getChildren()).hasSize(1);
            assertThat(tree.get(0).getChildren().get(0).getDepth()).isEqualTo(1);
            assertThat(tree.get(0).getChildren().get(0).getChildren().get(0).getDepth()).isEqualTo(2);
        }

        @Test
        @DisplayName("获取增强版树 - 空列表")
        void testGetEnhancedTree_Empty() {
            when(categoryRepository.findAllByOrderBySortOrderAsc())
                    .thenReturn(Collections.emptyList());

            List<CategoryTreeNode> tree = categoryEnhancedService.getEnhancedTree();

            assertThat(tree).isEmpty();
        }
    }

    // ==================== 拖拽排序与移动测试 ====================

    @Nested
    @DisplayName("拖拽排序与移动")
    class SortAndMoveTests {

        @Test
        @DisplayName("移动分类 - 循环引用检测")
        void testMoveCategory_CircularReference() {
            // 尝试将 rootCategory (id=1) 移动到 grandchildCategory (id=3) 下，这会形成循环
            when(categoryRepository.findById(1L)).thenReturn(Optional.of(rootCategory));
            when(categoryRepository.findById(3L)).thenReturn(Optional.of(grandchildCategory));

            // 递归检测: isDescendant(1, 3) -> parentId of 3 is 2, check isDescendant(1, 2)
            // -> parentId of 2 is 1, check isDescendant(1, 1) -> true
            when(categoryRepository.findById(2L)).thenReturn(Optional.of(childCategory));

            CategoryMoveRequest request = new CategoryMoveRequest();
            request.setCategoryId(1L);
            request.setNewParentId(3L);

            assertThrows(IllegalArgumentException.class, () -> {
                categoryEnhancedService.moveCategory(request);
            });
        }

        @Test
        @DisplayName("移动分类 - 正常移动")
        void testMoveCategory_Success() {
            // 将 childCategory (id=2) 的 parentId 从 1 改为 0 (提升为根节点)
            when(categoryRepository.findById(2L)).thenReturn(Optional.of(childCategory));
            when(categoryRepository.save(any(Category.class))).thenReturn(childCategory);

            CategoryMoveRequest request = new CategoryMoveRequest();
            request.setCategoryId(2L);
            request.setNewParentId(0L);

            Category result = categoryEnhancedService.moveCategory(request);

            assertThat(result).isNotNull();
            verify(categoryRepository).save(any(Category.class));
        }

        @Test
        @DisplayName("移动分类 - 目标分类不存在")
        void testMoveCategory_TargetNotFound() {
            when(categoryRepository.findById(999L)).thenReturn(Optional.empty());

            CategoryMoveRequest request = new CategoryMoveRequest();
            request.setCategoryId(999L);
            request.setNewParentId(1L);

            Category result = categoryEnhancedService.moveCategory(request);

            assertThat(result).isNull();
        }

        @Test
        @DisplayName("批量更新排序")
        void testUpdateSortOrder() {
            when(categoryRepository.findById(1L)).thenReturn(Optional.of(rootCategory));
            when(categoryRepository.findById(2L)).thenReturn(Optional.of(childCategory));
            when(categoryRepository.save(any(Category.class))).thenReturn(rootCategory, childCategory);

            CategorySortRequest.SortItem item1 = new CategorySortRequest.SortItem();
            item1.setId(1L);
            item1.setSortOrder(2);

            CategorySortRequest.SortItem item2 = new CategorySortRequest.SortItem();
            item2.setId(2L);
            item2.setSortOrder(1);

            CategorySortRequest request = new CategorySortRequest();
            request.setItems(Arrays.asList(item1, item2));

            List<Category> result = categoryEnhancedService.updateSortOrder(request);

            assertThat(result).hasSize(2);
            verify(categoryRepository, times(2)).save(any(Category.class));
        }
    }

    // ==================== 分类-标签绑定测试 ====================

    @Nested
    @DisplayName("分类-标签绑定")
    class BindingTests {

        @Test
        @DisplayName("绑定标签到分类")
        void testBindTags() {
            doNothing().when(categoryTagBindingRepository).deleteByCategoryId(1L);
            when(categoryTagBindingRepository.save(any(CategoryTagBinding.class)))
                    .thenReturn(new CategoryTagBinding());

            CategoryTagBindingRequest request = new CategoryTagBindingRequest();
            request.setCategoryId(1L);
            request.setTagIds(Arrays.asList(1L, 2L, 3L));

            List<CategoryTagBinding> result = categoryEnhancedService.bindTags(request);

            assertThat(result).hasSize(3);
            verify(categoryTagBindingRepository).deleteByCategoryId(1L);
            verify(categoryTagBindingRepository, times(3)).save(any(CategoryTagBinding.class));
        }

        @Test
        @DisplayName("获取分类绑定的标签")
        void testGetBoundTags() {
            CategoryTagBinding binding = new CategoryTagBinding();
            binding.setCategoryId(1L);
            binding.setTagId(1L);

            when(categoryTagBindingRepository.findByCategoryId(1L))
                    .thenReturn(Collections.singletonList(binding));

            Tag tag = new Tag();
            tag.setId(1L);
            tag.setName("Java");
            tag.setColor("#409EFF");
            tag.setArticleCount(5);
            when(tagRepository.findByIdIn(anyList())).thenReturn(Collections.singletonList(tag));

            List<TagBriefDTO> result = categoryEnhancedService.getBoundTags(1L);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getName()).isEqualTo("Java");
        }

        @Test
        @DisplayName("根据标签反向查找分类")
        void testGetCategoriesByTag() {
            CategoryTagBinding binding = new CategoryTagBinding();
            binding.setCategoryId(1L);
            binding.setTagId(1L);

            when(categoryTagBindingRepository.findByTagId(1L))
                    .thenReturn(Collections.singletonList(binding));
            when(categoryRepository.findByIdIn(anyList()))
                    .thenReturn(Collections.singletonList(rootCategory));

            List<Category> result = categoryEnhancedService.getCategoriesByTag(1L);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getName()).isEqualTo("技术文章");
        }
    }

    // ==================== 有效性校验测试 ====================

    @Nested
    @DisplayName("有效性校验")
    class ValidationTests {

        @Test
        @DisplayName("校验所有分类 - 无问题")
        void testValidateAll_Valid() {
            List<Category> all = Arrays.asList(rootCategory, childCategory);
            when(categoryRepository.findAll()).thenReturn(all);
            when(categoryRepository.existsByParentId(anyLong())).thenReturn(false);
            when(articleRepository.countByCategoryId(anyLong())).thenReturn(1L);

            CategoryValidationResult result = categoryEnhancedService.validateAll();

            assertThat(result.isValid()).isTrue();
            assertThat(result.isHasCircularReference()).isFalse();
            assertThat(result.getOrphanNodeIds()).isEmpty();
        }

        @Test
        @DisplayName("校验所有分类 - 检测无效父节点")
        void testValidateAll_InvalidParent() {
            Category orphan = new Category();
            orphan.setId(10L);
            orphan.setName("孤立分类");
            orphan.setParentId(999L);  // 父节点不存在

            List<Category> all = Arrays.asList(rootCategory, orphan);
            when(categoryRepository.findAll()).thenReturn(all);
            when(categoryRepository.existsByParentId(anyLong())).thenReturn(false);
            when(articleRepository.countByCategoryId(anyLong())).thenReturn(0L);

            CategoryValidationResult result = categoryEnhancedService.validateAll();

            assertThat(result.isValid()).isFalse();
            assertThat(result.getInvalidParentIds()).contains(10L);
            assertThat(result.getOrphanNodeIds()).contains(10L);
        }
    }

    // ==================== 清理工具测试 ====================

    @Nested
    @DisplayName("清理工具")
    class CleanTests {

        @Test
        @DisplayName("修复孤立节点")
        void testRepairOrphanNodes() {
            Category orphan = new Category();
            orphan.setId(10L);
            orphan.setName("孤立分类");
            orphan.setParentId(999L);  // 不存在的父节点

            List<Category> all = Arrays.asList(rootCategory, orphan);
            when(categoryRepository.findAll()).thenReturn(all);
            when(categoryRepository.save(any(Category.class))).thenReturn(orphan);

            int repaired = categoryEnhancedService.repairOrphanNodes();

            assertThat(repaired).isEqualTo(1);
            assertThat(orphan.getParentId()).isEqualTo(0L);
        }

        @Test
        @DisplayName("清理空分类 - Dry Run 模式")
        void testCleanEmptyCategories_DryRun() {
            List<Category> all = Collections.singletonList(childCategory);
            when(categoryRepository.findAll()).thenReturn(all);
            when(categoryRepository.existsByParentId(2L)).thenReturn(false);  // 叶子节点
            when(articleRepository.countByCategoryId(2L)).thenReturn(0L);  // 无文章

            Map<String, Object> result = categoryEnhancedService.cleanEmptyCategories(true);

            assertThat(result.get("dryRun")).isEqualTo(true);
            assertThat(result.get("emptyCount")).isEqualTo(1);
            @SuppressWarnings("unchecked")
            List<Long> emptyIds = (List<Long>) result.get("emptyIds");
            assertThat(emptyIds).contains(2L);
            // 不应执行删除
            verify(categoryRepository, never()).deleteById(anyLong());
        }

        @Test
        @DisplayName("清理空分类 - 实际删除")
        void testCleanEmptyCategories_Delete() {
            List<Category> all = Collections.singletonList(childCategory);
            when(categoryRepository.findAll()).thenReturn(all);
            when(categoryRepository.existsByParentId(2L)).thenReturn(false);
            when(articleRepository.countByCategoryId(2L)).thenReturn(0L);
            doNothing().when(categoryTagBindingRepository).deleteByCategoryId(2L);
            doNothing().when(categoryRepository).deleteById(2L);

            Map<String, Object> result = categoryEnhancedService.cleanEmptyCategories(false);

            assertThat(result.get("dryRun")).isEqualTo(false);
            assertThat(result.get("deleted")).isEqualTo(true);
            verify(categoryRepository).deleteById(2L);
        }

        @Test
        @DisplayName("清理空分类 - 有文章的分类不被删除")
        void testCleanEmptyCategories_HasArticles() {
            List<Category> all = Collections.singletonList(childCategory);
            when(categoryRepository.findAll()).thenReturn(all);
            when(categoryRepository.existsByParentId(2L)).thenReturn(false);
            when(articleRepository.countByCategoryId(2L)).thenReturn(5L);  // 有文章

            Map<String, Object> result = categoryEnhancedService.cleanEmptyCategories(false);

            assertThat(result.get("emptyCount")).isEqualTo(0);
            verify(categoryRepository, never()).deleteById(anyLong());
        }
    }
}
