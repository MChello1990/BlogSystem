package org.vgstd.blogsystem.controller;

import org.springframework.web.bind.annotation.*;
import org.vgstd.blogsystem.aop.LogOperation;
import org.vgstd.blogsystem.common.Result;
import org.vgstd.blogsystem.entity.Comment;
import org.vgstd.blogsystem.service.CommentService;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/comment")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long articleId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        org.vgstd.blogsystem.common.PageQuery req = new org.vgstd.blogsystem.common.PageQuery();
        req.setPage(page);
        req.setSize(size);
        req.setKeyword(keyword);
        return Result.success(commentService.getPage(req, articleId, status));
    }

    @GetMapping("/{id}")
    public Result<Comment> getById(@PathVariable Long id) {
        return Result.success(commentService.getById(id));
    }

    /**
     * 获取评论统计数据
     */
    @GetMapping("/statistics")
    public Result<Map<String, Object>> statistics() {
        return Result.success(commentService.getStatistics());
    }

    /**
     * 获取最新评论
     */
    @GetMapping("/recent")
    public Result<List<Comment>> recent(@RequestParam(defaultValue = "10") int limit) {
        return Result.success(commentService.getRecent(limit));
    }

    @PostMapping
    public Result<Comment> save(@RequestBody Comment comment) {
        if (comment.getStatus() == null) comment.setStatus("PENDING");
        return Result.success(commentService.save(comment));
    }

    @PutMapping("/{id}/status")
    @LogOperation(module = "评论管理", action = "审核", description = "审核评论")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam String status) {
        commentService.updateStatus(id, status);
        return Result.success("审核成功", null);
    }

    @PutMapping("/batch-status")
    @LogOperation(module = "评论管理", action = "批量审核", description = "批量审核评论")
    public Result<Void> batchUpdateStatus(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Integer> idInts = (List<Integer>) body.get("ids");
        List<Long> ids = idInts.stream().map(Long::valueOf).toList();
        String status = (String) body.get("status");
        commentService.batchUpdateStatus(ids, status);
        return Result.success("批量审核成功", null);
    }

    @DeleteMapping("/{id}")
    @LogOperation(module = "评论管理", action = "删除", description = "删除评论")
    public Result<Void> delete(@PathVariable Long id) {
        commentService.delete(id);
        return Result.success("删除成功", null);
    }

    @DeleteMapping("/batch")
    @LogOperation(module = "评论管理", action = "批量删除", description = "批量删除评论")
    public Result<Map<String, Object>> batchDelete(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Integer> idInts = (List<Integer>) body.get("ids");
        List<Long> ids = idInts.stream().map(Long::valueOf).toList();
        return Result.success("批量删除成功", commentService.batchDelete(ids));
    }
}
