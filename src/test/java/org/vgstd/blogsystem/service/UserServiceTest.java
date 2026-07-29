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
import org.vgstd.blogsystem.entity.User;
import org.vgstd.blogsystem.repository.UserRepository;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService 单元测试")
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");
        testUser.setPassword("password123");
        testUser.setNickname("Test User");
        testUser.setEmail("test@example.com");
        testUser.setRole("USER");
        testUser.setStatus("ACTIVE");
    }

    // ==================== 注册测试 ====================

    @Nested
    @DisplayName("注册功能")
    class RegisterTests {

        @Test
        @DisplayName("注册成功 - 新用户")
        void testRegister_Success() {
            when(userRepository.existsByUsername("newuser")).thenReturn(false);
            when(userRepository.save(any(User.class))).thenAnswer(inv -> {
                User u = inv.getArgument(0);
                u.setId(2L);
                return u;
            });

            User input = new User();
            input.setUsername("newuser");
            input.setPassword("pass123");

            User result = userService.register(input);

            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(2L);
            assertThat(result.getRole()).isEqualTo("USER");
            assertThat(result.getStatus()).isEqualTo("ACTIVE");
            assertThat(result.getPassword()).isNull(); // 密码不应返回
            verify(userRepository).existsByUsername("newuser");
            verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("注册成功 - 无昵称时使用用户名作为昵称")
        void testRegister_NoNickname_UsesUsername() {
            when(userRepository.existsByUsername("newuser")).thenReturn(false);
            when(userRepository.save(any(User.class))).thenAnswer(inv -> {
                User u = inv.getArgument(0);
                u.setId(3L);
                return u;
            });

            User input = new User();
            input.setUsername("newuser");
            input.setPassword("pass123");
            // nickname 为 null

            User result = userService.register(input);
            assertThat(result.getNickname()).isEqualTo("newuser"); // 无昵称时自动使用用户名
        }

        @Test
        @DisplayName("注册失败 - 用户名已存在")
        void testRegister_DuplicateUsername() {
            when(userRepository.existsByUsername("existinguser")).thenReturn(true);

            User input = new User();
            input.setUsername("existinguser");
            input.setPassword("pass123");

            User result = userService.register(input);

            assertThat(result).isNull();
            verify(userRepository, never()).save(any(User.class));
        }
    }

    // ==================== 登录测试 ====================

    @Nested
    @DisplayName("登录功能")
    class LoginTests {

        @Test
        @DisplayName("登录成功")
        void testLogin_Success() {
            when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));

            User result = userService.login("testuser", "password123");

            assertThat(result).isNotNull();
            assertThat(result.getUsername()).isEqualTo("testuser");
            assertThat(result.getPassword()).isNull();
        }

        @Test
        @DisplayName("登录失败 - 密码错误")
        void testLogin_WrongPassword() {
            when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));

            User result = userService.login("testuser", "wrongpassword");

            assertThat(result).isNull();
        }

        @Test
        @DisplayName("登录失败 - 用户不存在")
        void testLogin_UserNotFound() {
            when(userRepository.findByUsername("nobody")).thenReturn(Optional.empty());

            User result = userService.login("nobody", "password123");

            assertThat(result).isNull();
        }

        @Test
        @DisplayName("登录失败 - 账号已禁用")
        void testLogin_DisabledUser() {
            testUser.setStatus("DISABLED");
            when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));

            User result = userService.login("testuser", "password123");

            assertThat(result).isNull();
        }
    }

    // ==================== CRUD 测试 ====================

    @Nested
    @DisplayName("CRUD 操作")
    class CrudTests {

        @Test
        @DisplayName("根据ID查询 - 存在")
        void testGetById_Found() {
            when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));

            User result = userService.getById(1L);

            assertThat(result).isNotNull();
            assertThat(result.getUsername()).isEqualTo("testuser");
        }

        @Test
        @DisplayName("根据ID查询 - 不存在")
        void testGetById_NotFound() {
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            User result = userService.getById(999L);

            assertThat(result).isNull();
        }

        @Test
        @DisplayName("新增用户")
        void testSave() {
            when(userRepository.save(any(User.class))).thenReturn(testUser);

            User result = userService.save(testUser);

            assertThat(result).isNotNull();
            verify(userRepository).save(testUser);
        }

        @Test
        @DisplayName("更新用户 - 成功")
        void testUpdate_Success() {
            when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
            when(userRepository.save(any(User.class))).thenReturn(testUser);

            User updateData = new User();
            updateData.setId(1L);
            updateData.setNickname("Updated Name");
            updateData.setEmail("updated@example.com");
            updateData.setRole("ADMIN");
            updateData.setStatus("ACTIVE");

            User result = userService.update(updateData);

            assertThat(result).isNotNull();
            verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("更新用户 - 包含密码")
        void testUpdate_WithPassword() {
            when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
            when(userRepository.save(any(User.class))).thenReturn(testUser);

            User updateData = new User();
            updateData.setId(1L);
            updateData.setPassword("newpassword");

            userService.update(updateData);

            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(captor.capture());
            assertThat(captor.getValue().getPassword()).isEqualTo("newpassword");
        }

        @Test
        @DisplayName("更新用户 - 用户不存在")
        void testUpdate_NotFound() {
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            User updateData = new User();
            updateData.setId(999L);

            User result = userService.update(updateData);

            assertThat(result).isNull();
            verify(userRepository, never()).save(any(User.class));
        }

        @Test
        @DisplayName("删除用户")
        void testDelete() {
            doNothing().when(userRepository).deleteById(1L);

            userService.delete(1L);

            verify(userRepository).deleteById(1L);
        }
    }

    // ==================== 批量操作测试 ====================

    @Nested
    @DisplayName("批量操作")
    class BatchOperationTests {

        @Test
        @DisplayName("批量更新状态")
        void testBatchUpdateStatus() {
            List<Long> ids = Arrays.asList(1L, 2L, 3L);
            User user1 = new User(); user1.setId(1L); user1.setStatus("ACTIVE");
            User user2 = new User(); user2.setId(2L); user2.setStatus("ACTIVE");
            User user3 = new User(); user3.setId(3L); user3.setStatus("ACTIVE");

            when(userRepository.findById(1L)).thenReturn(Optional.of(user1));
            when(userRepository.findById(2L)).thenReturn(Optional.of(user2));
            when(userRepository.findById(3L)).thenReturn(Optional.of(user3));

            userService.batchUpdateStatus(ids, "DISABLED");

            assertThat(user1.getStatus()).isEqualTo("DISABLED");
            assertThat(user2.getStatus()).isEqualTo("DISABLED");
            assertThat(user3.getStatus()).isEqualTo("DISABLED");
            verify(userRepository, times(3)).save(any(User.class));
        }

        @Test
        @DisplayName("批量删除")
        void testBatchDelete() {
            List<Long> ids = Arrays.asList(1L, 2L, 3L);
            doNothing().when(userRepository).deleteById(anyLong());

            userService.batchDelete(ids);

            verify(userRepository, times(3)).deleteById(anyLong());
        }
    }

    // ==================== 分页查询测试 ====================

    @Test
    @DisplayName("分页查询 - 无关键词")
    void testGetPage_NoKeyword() {
        PageQuery req = new PageQuery();
        req.setPage(1);
        req.setSize(10);

        List<User> users = Collections.singletonList(testUser);
        Page<User> page = new PageImpl<>(users, PageRequest.of(0, 10), 1);

        when(userRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

        Map<String, Object> result = userService.getPage(req);

        assertThat(result).containsKeys("list", "total");
        assertThat(result.get("total")).isEqualTo(1L);
        assertThat((List<?>) result.get("list")).hasSize(1);
    }

    @Test
    @DisplayName("分页查询 - 带关键词")
    void testGetPage_WithKeyword() {
        PageQuery req = new PageQuery();
        req.setPage(1);
        req.setSize(10);
        req.setKeyword("test");

        Page<User> emptyPage = new PageImpl<>(Collections.emptyList(),
                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createTime")), 0);

        when(userRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(emptyPage);

        Map<String, Object> result = userService.getPage(req);

        assertThat(result.get("total")).isEqualTo(0L);
        assertThat((List<?>) result.get("list")).isEmpty();
    }
}
