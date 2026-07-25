package org.vgstd.blogsystem.controller;

import org.springframework.web.bind.annotation.*;
import org.vgstd.blogsystem.aop.LogOperation;
import org.vgstd.blogsystem.common.Result;
import org.vgstd.blogsystem.entity.FriendLink;
import org.vgstd.blogsystem.service.FriendLinkService;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/friend-link")
public class FriendLinkController {

    private final FriendLinkService friendLinkService;

    public FriendLinkController(FriendLinkService friendLinkService) {
        this.friendLinkService = friendLinkService;
    }

    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        org.vgstd.blogsystem.common.PageQuery req = new org.vgstd.blogsystem.common.PageQuery();
        req.setPage(page);
        req.setSize(size);
        return Result.success(friendLinkService.getPage(req));
    }

    @GetMapping("/all")
    public Result<List<FriendLink>> all() {
        return Result.success(friendLinkService.getAll());
    }

    @GetMapping("/{id}")
    public Result<FriendLink> getById(@PathVariable Long id) {
        return Result.success(friendLinkService.getById(id));
    }

    @PostMapping
    @LogOperation(module = "友情链接", action = "新增", description = "新增友情链接")
    public Result<FriendLink> save(@RequestBody FriendLink link) {
        return Result.success("新增成功", friendLinkService.save(link));
    }

    @PutMapping("/{id}")
    @LogOperation(module = "友情链接", action = "编辑", description = "编辑友情链接")
    public Result<FriendLink> update(@PathVariable Long id, @RequestBody FriendLink link) {
        link.setId(id);
        FriendLink updated = friendLinkService.update(link);
        if (updated != null) {
            return Result.success("更新成功", updated);
        }
        return Result.error("友情链接不存在");
    }

    @DeleteMapping("/{id}")
    @LogOperation(module = "友情链接", action = "删除", description = "删除友情链接")
    public Result<Void> delete(@PathVariable Long id) {
        friendLinkService.delete(id);
        return Result.success("删除成功", null);
    }
}
