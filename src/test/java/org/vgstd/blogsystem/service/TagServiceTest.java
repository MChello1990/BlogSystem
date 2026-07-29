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
import org.vgstd.blogsystem.entity.Tag;
import org.vgstd.blogsystem.repository.ArticleTagRepository;
import org.vgstd.blogsystem.repository.TagRepository;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TagService 单元测试")
class TagServiceTest {

    @Mock
    private TagRepository tagRepository;
    @Mock
    private ArticleTagRepository articleTagRepository;

    @InjectMocks
    private TagService tagService;

    private Tag testTag;

    @BeforeEach
    void setUp() {
        testTag = new Tag();
        testTag.setId(1L);
        testTag.setName("Java");
        testTag.setColor("#409EFF");
        testTag.setArticleCount(5);
    }

    // ==================== 查询测试 ====================

    @Nested
    @DisplayName("查询功能")
    class QueryTests {

        @Test
        @DisplayName("获取所有标签")
        void testGetAll() {
            when(tagRepository.findAll()).thenReturn(Collections.singletonList(testTag));

            List<Tag> result = tagService.getAll();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getName()).isEqualTo("Java");
        }

        @Test
        @DisplayName("根据ID查询 - 存在")
        void testGetById_Found() {
            when(tagRepository.findById(1L)).thenReturn(Optional.of(testTag));

            Tag result = tagService.getById(1L);

            assertThat(result).isNotNull();
            assertThat(result.getName()).isEqualTo("Java");
        }

        @Test
        @DisplayName("根据ID查询 - 不存在")
        void testGetById_NotFound() {
            when(tagRepository.findById(999L)).thenReturn(Optional.empty());

            Tag result = tagService.getById(999L);

            assertThat(result).isNull();
        }
    }

    // ==================== CRUD 测试 ====================

    @Nested
    @DisplayName("CRUD 操作")
    class CrudTests {

        @Test
        @DisplayName("新增标签")
        void testSave() {
            when(tagRepository.save(any(Tag.class))).thenReturn(testTag);

            Tag result = tagService.save(testTag);

            assertThat(result).isNotNull();
            verify(tagRepository).save(testTag);
        }

        @Test
        @DisplayName("更新标签 - 成功")
        void testUpdate_Success() {
            when(tagRepository.findById(1L)).thenReturn(Optional.of(testTag));
            when(tagRepository.save(any(Tag.class))).thenReturn(testTag);

            Tag updateData = new Tag();
            updateData.setId(1L);
            updateData.setName("Spring Boot");
            updateData.setColor("#67C23A");

            Tag result = tagService.update(updateData);

            assertThat(result).isNotNull();
            ArgumentCaptor<Tag> captor = ArgumentCaptor.forClass(Tag.class);
            verify(tagRepository).save(captor.capture());
            assertThat(captor.getValue().getName()).isEqualTo("Spring Boot");
            assertThat(captor.getValue().getColor()).isEqualTo("#67C23A");
        }

        @Test
        @DisplayName("更新标签 - 不存在")
        void testUpdate_NotFound() {
            when(tagRepository.findById(999L)).thenReturn(Optional.empty());

            Tag updateData = new Tag();
            updateData.setId(999L);

            Tag result = tagService.update(updateData);

            assertThat(result).isNull();
            verify(tagRepository, never()).save(any(Tag.class));
        }

        @Test
        @DisplayName("删除标签")
        void testDelete() {
            doNothing().when(tagRepository).deleteById(1L);

            tagService.delete(1L);

            verify(tagRepository).deleteById(1L);
        }
    }

    // ==================== 文章计数同步测试 ====================

    @Test
    @DisplayName("同步标签文章计数")
    void testUpdateArticleCount() {
        when(articleTagRepository.countByTagId(1L)).thenReturn(10);
        when(tagRepository.findById(1L)).thenReturn(Optional.of(testTag));

        tagService.updateArticleCount(1L);

        ArgumentCaptor<Tag> captor = ArgumentCaptor.forClass(Tag.class);
        verify(tagRepository).save(captor.capture());
        assertThat(captor.getValue().getArticleCount()).isEqualTo(10);
    }
}
