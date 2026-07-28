package org.vgstd.blogsystem.controller;

import org.springframework.web.bind.annotation.*;
import org.vgstd.blogsystem.aop.LogOperation;
import org.vgstd.blogsystem.common.Result;
import org.vgstd.blogsystem.entity.User;
import org.vgstd.blogsystem.service.UserService;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public Result<User> register(@RequestBody User user) {
        if (user.getUsername() == null || user.getUsername().isEmpty()) {
            return Result.error("用户名不能为空");
        }
        if (user.getPassword() == null || user.getPassword().isEmpty()) {
            return Result.error("密码不能为空");
        }
        User registered = userService.register(user);
        if (registered != null) {
            return Result.success("注册成功", registered);
        }
        return Result.error("用户名已存在");
    }

    @PostMapping("/login")
    public Result<User> login(@RequestBody User user) {
        User loginUser = userService.login(user.getUsername(), user.getPassword());
        if (loginUser != null) {
            return Result.success("登录成功", loginUser);
        }
        return Result.error(401, "用户名或密码错误");
    }

    @GetMapping
    @LogOperation(module = "用户管理", action = "查询", description = "查询用户列表")
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        org.vgstd.blogsystem.common.PageQuery req = new org.vgstd.blogsystem.common.PageQuery();
        req.setPage(page);
        req.setSize(size);
        req.setKeyword(keyword);
        return Result.success(userService.getPage(req));
    }

    @GetMapping("/{id}")
    public Result<User> getById(@PathVariable Long id) {
        return Result.success(userService.getById(id));
    }

    @PostMapping
    @LogOperation(module = "用户管理", action = "新增", description = "新增用户")
    public Result<User> save(@RequestBody User user) {
        if (user.getPassword() == null || user.getPassword().isEmpty()) {
            user.setPassword("123456");
        }
        return Result.success("新增成功", userService.save(user));
    }

    @PutMapping("/{id}")
    @LogOperation(module = "用户管理", action = "编辑", description = "编辑用户")
    public Result<User> update(@PathVariable Long id, @RequestBody User user) {
        user.setId(id);
        User updated = userService.update(user);
        if (updated != null) {
            return Result.success("更新成功", updated);
        }
        return Result.error("用户不存在");
    }

    @DeleteMapping("/{id}")
    @LogOperation(module = "用户管理", action = "删除", description = "删除用户")
    public Result<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return Result.success("删除成功", null);
    }

    @PutMapping("/batch-status")
    @LogOperation(module = "用户管理", action = "编辑", description = "批量修改用户状态")
    public Result<Void> batchStatus(@RequestBody org.vgstd.blogsystem.dto.BatchOperationRequest request,
                                    @RequestParam String status) {
        userService.batchUpdateStatus(request.getIds(), status);
        return Result.success("批量更新成功", null);
    }

    @DeleteMapping("/batch")
    @LogOperation(module = "用户管理", action = "删除", description = "批量删除用户")
    public Result<Void> batchDelete(@RequestBody org.vgstd.blogsystem.dto.BatchOperationRequest request) {
        userService.batchDelete(request.getIds());
        return Result.success("批量删除成功", null);
    }
}
