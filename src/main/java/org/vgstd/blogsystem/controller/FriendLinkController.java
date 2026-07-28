package org.vgstd.blogsystem.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import org.vgstd.blogsystem.aop.LogOperation;
import org.vgstd.blogsystem.common.Result;
import org.vgstd.blogsystem.entity.FriendLink;
import org.vgstd.blogsystem.entity.FriendLinkClickLog;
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
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        org.vgstd.blogsystem.common.PageQuery req = new org.vgstd.blogsystem.common.PageQuery();
        req.setPage(page);
        req.setSize(size);
        req.setKeyword(keyword);
        return Result.success(friendLinkService.getPage(req));
    }

    @GetMapping("/all")
    public Result<List<FriendLink>> all() {
        return Result.success(friendLinkService.getAll());
    }

    @GetMapping("/active")
    public Result<List<FriendLink>> active() {
        return Result.success(friendLinkService.getActiveLinks());
    }

    @GetMapping("/statistics")
    public Result<Map<String, Object>> statistics() {
        return Result.success(friendLinkService.getStatistics());
    }

    /**
     * 获取最近点击日志
     */
    @GetMapping("/click-logs")
    public Result<List<FriendLinkClickLog>> clickLogs(
            @RequestParam(defaultValue = "10") int limit) {
        return Result.success(friendLinkService.getRecentClickLogs(limit));
    }

    @GetMapping("/{id}")
    public Result<FriendLink> getById(@PathVariable Long id) {
        return Result.success(friendLinkService.getById(id));
    }

    /**
     * 点击友链 - 记录点击并返回链接URL
     */
    @PostMapping("/{id}/click")
    public Result<Map<String, String>> click(@PathVariable Long id, HttpServletRequest request) {
        String ip = getClientIp(request);
        String url = friendLinkService.clickAndGetUrl(id, ip);
        if (url != null) {
            Map<String, String> data = new java.util.HashMap<>();
            data.put("url", url);
            return Result.success(data);
        }
        return Result.error("友情链接不存在");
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

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 多级代理取第一个
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
