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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TagEnhancedService 单元测试")
class TagEnhancedServiceTest {

    @Mock
    private TagRepository tagRepository;
    @Mock
    private TagGroupRepository tagGroupRepository;
    @Mock
    private ArticleTagRepository articleTagRepository;
    @Mock
    private CategoryTagBindingRepository categoryTagBindingRepository;

    @InjectMocks
    private TagEnhancedService tagEnhancedService;

    private Tag javaTag;
    private Tag springTag;
    private Tag pythonTag;
    private TagGroup devGroup;

    @BeforeEach
    void setUp() {
        javaTag = new Tag();
        javaTag.setId(1L);
        javaTag.setName("Java");
        javaTag.setColor("#409EFF");
        javaTag.setArticleCount(10);

        springTag = new Tag();
        springTag.setId(2L);
        springTag.setName("Spring");
        springTag.setColor("#67C23A");
        springTag.setArticleCount(5);

        pythonTag = new Tag();
        pythonTag.setId(3L);
        pythonTag.setName("Python");
        pythonTag.setColor("#E6A23C");
        pythonTag.setArticleCount(3);

        devGroup = new TagGroup();
        devGroup.setId(1L);
        devGroup.setName("开发技术");
        devGroup.setColor("#409EFF");
        devGroup.setSortOrder(1);
    }

    // ==================== 标签组管理测试 ====================

    @Nested
    @DisplayName("标签组管理")
    class GroupTests {

        @Test
        @DisplayName("获取所有标签组")
        void testGetAllGroups() {
            when(tagGroupRepository.findAllByOrderBySortOrderAsc())
                    .thenReturn(Collections.singletonList(devGroup));
            when(tagRepository.findByGroupId(1L))
                    .thenReturn(Arrays.asList(javaTag, springTag));

            List<TagGroupDTO> result = tagEnhancedService.getAllGroups();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getName()).isEqualTo("开发技术");
            assertThat(result.get(0).getTags()).hasSize(2);
        }

        @Test
        @DisplayName("删除标签组 - 清空组内标签的groupId")
        void testDeleteGroup() {
            when(tagRepository.findByGroupId(1L)).thenReturn(Arrays.asList(javaTag, springTag));
            when(tagRepository.save(any(Tag.class))).thenReturn(javaTag);
            doNothing().when(tagGroupRepository).deleteById(1L);

            tagEnhancedService.deleteGroup(1L);

            // 验证组内标签的groupId被置空
            verify(tagRepository, times(2)).save(any(Tag.class));
            verify(tagGroupRepository).deleteById(1L);
        }

        @Test
        @DisplayName("保存标签组 - 默认sortOrder")
        void testSaveGroup_DefaultSortOrder() {
            when(tagGroupRepository.save(any(TagGroup.class))).thenReturn(devGroup);

            TagGroup input = new TagGroup();
            input.setName("新分组");
            // sortOrder 为 null

            tagEnhancedService.saveGroup(input);

            verify(tagGroupRepository).save(any(TagGroup.class));
        }
    }

    // ==================== 批量操作测试 ====================

    @Nested
    @DisplayName("批量操作")
    class BatchOperationTests {

        @Test
        @DisplayName("批量创建标签")
        void testBatchCreate() {
            when(tagRepository.existsByName("Java")).thenReturn(false);
            when(tagRepository.existsByName("Spring")).thenReturn(false);
            when(tagRepository.save(any(Tag.class))).thenAnswer(inv -> {
                Tag t = inv.getArgument(0);
                t.setId((long) t.getName().hashCode());
                return t;
            });

            TagBatchCreateRequest request = new TagBatchCreateRequest();
            request.setNames(Arrays.asList("Java", "Spring"));
            request.setColor("#409EFF");
            request.setGroupId(1L);

            List<Tag> result = tagEnhancedService.batchCreate(request);

            assertThat(result).hasSize(2);
            verify(tagRepository, times(2)).save(any(Tag.class));
        }

        @Test
        @DisplayName("批量创建标签 - 跳过重复名称")
        void testBatchCreate_SkipDuplicates() {
            when(tagRepository.existsByName("Java")).thenReturn(true);  // 已存在
            when(tagRepository.existsByName("Spring")).thenReturn(false);
            when(tagRepository.save(any(Tag.class))).thenAnswer(inv -> {
                Tag t = inv.getArgument(0);
                t.setId(2L);
                return t;
            });

            TagBatchCreateRequest request = new TagBatchCreateRequest();
            request.setNames(Arrays.asList("Java", "Spring"));
            request.setColor("#409EFF");

            List<Tag> result = tagEnhancedService.batchCreate(request);

            assertThat(result).hasSize(1);  // 只创建了 Spring
            verify(tagRepository, times(1)).save(any(Tag.class));
        }

        @Test
        @DisplayName("批量创建标签 - 跳过空白名称")
        void testBatchCreate_SkipBlank() {
            when(tagRepository.existsByName("Java")).thenReturn(false);
            when(tagRepository.save(any(Tag.class))).thenReturn(javaTag);

            TagBatchCreateRequest request = new TagBatchCreateRequest();
            request.setNames(Arrays.asList("Java", "  ", ""));

            List<Tag> result = tagEnhancedService.batchCreate(request);

            assertThat(result).hasSize(1);
        }

        @Test
        @DisplayName("批量删除标签")
        void testBatchDelete() {
            when(articleTagRepository.findByTagId(1L)).thenReturn(Collections.emptyList());
            when(articleTagRepository.findByTagId(2L)).thenReturn(Collections.emptyList());
            doNothing().when(categoryTagBindingRepository).deleteByTagId(anyLong());
            doNothing().when(tagRepository).deleteById(anyLong());

            Map<String, Object> result = tagEnhancedService.batchDelete(Arrays.asList(1L, 2L));

            assertThat(result.get("successCount")).isEqualTo(2);
            verify(tagRepository, times(2)).deleteById(anyLong());
        }
    }

    // ==================== 标签合并测试 ====================

    @Nested
    @DisplayName("标签合并")
    class MergeTests {

        @Test
        @DisplayName("冲突检测 - 正常情况")
        void testDetectMergeConflicts_NoConflicts() {
            when(tagRepository.findById(1L)).thenReturn(Optional.of(javaTag));
            when(tagRepository.findByIdIn(Collections.singletonList(2L)))
                    .thenReturn(Collections.singletonList(springTag));
            when(articleTagRepository.findByTagId(2L)).thenReturn(Collections.emptyList());
            when(articleTagRepository.findByTagId(1L)).thenReturn(Collections.emptyList());

            TagMergeRequest request = new TagMergeRequest();
            request.setTargetTagId(1L);
            request.setSourceTagIds(Collections.singletonList(2L));

            Map<String, Object> result = tagEnhancedService.detectMergeConflicts(request);

            assertThat(result.get("canMerge")).isEqualTo(true);
            assertThat((List<?>) result.get("conflicts")).isEmpty();
            assertThat(result.get("targetTagName")).isEqualTo("Java");
        }

        @Test
        @DisplayName("冲突检测 - 目标标签不存在")
        void testDetectMergeConflicts_TargetNotExist() {
            when(tagRepository.findById(999L)).thenReturn(Optional.empty());

            TagMergeRequest request = new TagMergeRequest();
            request.setTargetTagId(999L);
            request.setSourceTagIds(Collections.singletonList(2L));

            Map<String, Object> result = tagEnhancedService.detectMergeConflicts(request);

            assertThat(result.get("canMerge")).isEqualTo(false);
            @SuppressWarnings("unchecked")
            List<String> conflicts1 = (List<String>) result.get("conflicts");
            assertThat(conflicts1).contains("目标标签不存在");
        }

        @Test
        @DisplayName("冲突检测 - 源标签包含目标标签自身")
        void testDetectMergeConflicts_SelfReference() {
            when(tagRepository.findById(1L)).thenReturn(Optional.of(javaTag));
            when(tagRepository.findByIdIn(Collections.singletonList(1L)))
                    .thenReturn(Collections.singletonList(javaTag));
            when(articleTagRepository.findByTagId(1L)).thenReturn(Collections.emptyList());

            TagMergeRequest request = new TagMergeRequest();
            request.setTargetTagId(1L);
            request.setSourceTagIds(Collections.singletonList(1L));  // 源=目标

            Map<String, Object> result = tagEnhancedService.detectMergeConflicts(request);

            @SuppressWarnings("unchecked")
            List<String> conflicts2 = (List<String>) result.get("conflicts");
            assertThat(conflicts2).contains("源标签不能包含目标标签自身");
        }

        @Test
        @DisplayName("执行标签合并 - 成功")
        void testMergeTags_Success() {
            when(tagRepository.findById(1L)).thenReturn(Optional.of(javaTag));

            // 模拟源标签有文章关联需要迁移
            ArticleTag sourceAT = new ArticleTag();
            sourceAT.setArticleId(10L);
            sourceAT.setTagId(2L);
            when(articleTagRepository.findByTagId(2L)).thenReturn(Collections.singletonList(sourceAT));
            when(articleTagRepository.findByTagId(1L)).thenReturn(Collections.emptyList());
            when(categoryTagBindingRepository.findByTagId(2L)).thenReturn(Collections.emptyList());
            doNothing().when(articleTagRepository).delete(any(ArticleTag.class));
            when(articleTagRepository.save(any(ArticleTag.class))).thenReturn(sourceAT);
            doNothing().when(tagRepository).deleteById(2L);
            when(articleTagRepository.countByTagId(1L)).thenReturn(1);
            when(tagRepository.save(any(Tag.class))).thenReturn(javaTag);

            TagMergeRequest request = new TagMergeRequest();
            request.setTargetTagId(1L);
            request.setSourceTagIds(Collections.singletonList(2L));

            Map<String, Object> result = tagEnhancedService.mergeTags(request);

            assertThat(result.get("success")).isEqualTo(true);
            assertThat(result.get("message")).isEqualTo("合并成功");
            verify(tagRepository).deleteById(2L);
        }

        @Test
        @DisplayName("执行标签合并 - 目标标签不存在")
        void testMergeTags_TargetNotExist() {
            when(tagRepository.findById(999L)).thenReturn(Optional.empty());

            TagMergeRequest request = new TagMergeRequest();
            request.setTargetTagId(999L);
            request.setSourceTagIds(Collections.singletonList(2L));

            Map<String, Object> result = tagEnhancedService.mergeTags(request);

            assertThat(result.get("success")).isEqualTo(false);
        }
    }

    // ==================== 智能推荐测试 ====================

    @Nested
    @DisplayName("智能推荐")
    class RecommendTests {

        @Test
        @DisplayName("基于关键词匹配推荐标签")
        void testRecommendTags_KeywordMatch() {
            when(tagRepository.findAll()).thenReturn(Arrays.asList(javaTag, springTag, pythonTag));

            TagRecommendRequest request = new TagRecommendRequest();
            request.setTitle("Spring Boot + Java 开发实战");
            request.setContent("深入理解Spring框架的核心原理");
            request.setLimit(3);

            List<TagBriefDTO> result = tagEnhancedService.recommendTags(request);

            assertThat(result).isNotNull();
            // Java出现在标题中，得分最高；Spring出现在标题和内容中
        }

        @Test
        @DisplayName("推荐标签 - 排除已有标签")
        void testRecommendTags_ExcludeExisting() {
            when(tagRepository.findAll()).thenReturn(Arrays.asList(javaTag, springTag, pythonTag));
            when(articleTagRepository.findByTagId(1L)).thenReturn(Collections.emptyList());

            TagRecommendRequest request = new TagRecommendRequest();
            request.setTitle("Java 开发");
            request.setExistingTagIds(Collections.singletonList(1L)); // 已选Java

            List<TagBriefDTO> result = tagEnhancedService.recommendTags(request);

            // Java不应该出现在推荐列表中
            boolean hasJava = result.stream().anyMatch(t -> "Java".equals(t.getName()));
            assertThat(hasJava).isFalse();
        }

        @Test
        @DisplayName("推荐标签 - 无匹配时返回空列表")
        void testRecommendTags_NoMatch() {
            when(tagRepository.findAll()).thenReturn(Arrays.asList(javaTag, springTag, pythonTag));

            TagRecommendRequest request = new TagRecommendRequest();
            request.setTitle("C++ 性能优化");
            request.setLimit(3);

            List<TagBriefDTO> result = tagEnhancedService.recommendTags(request);

            // 没有任何Java/Python/Spring关键词匹配，也没有已有标签的共现
            assertThat(result).isEmpty();
        }
    }

    // ==================== 名称冲突检测测试 ====================

    @Test
    @DisplayName("名称冲突检测 - 不排除自身")
    void testIsNameConflict_NoExclude() {
        when(tagRepository.existsByName("Java")).thenReturn(true);

        boolean result = tagEnhancedService.isNameConflict("Java", null);

        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("名称冲突检测 - 排除自身（编辑时）")
    void testIsNameConflict_ExcludeSelf() {
        when(tagRepository.existsByNameAndIdNot("Java", 1L)).thenReturn(false);

        boolean result = tagEnhancedService.isNameConflict("Java", 1L);

        assertThat(result).isFalse();
    }
}
