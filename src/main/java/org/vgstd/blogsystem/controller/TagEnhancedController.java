package org.vgstd.blogsystem.controller;

import org.springframework.web.bind.annotation.*;
import org.vgstd.blogsystem.aop.LogOperation;
import org.vgstd.blogsystem.common.Result;
import org.vgstd.blogsystem.dto.*;
import org.vgstd.blogsystem.entity.Tag;
import org.vgstd.blogsystem.entity.TagGroup;
import org.vgstd.blogsystem.service.TagEnhancedService;
import java.util.List;
import java.util.Map;

/**
 * 标签管理增强控制器
 * 支持：批量操作、层级分组、合并与冲突检测、智能推荐
 */
@RestController
@RequestMapping("/api/tag/enhanced")
public class TagEnhancedController {

    private final TagEnhancedService tagEnhancedService;

    public TagEnhancedController(TagEnhancedService tagEnhancedService) {
        this.tagEnhancedService = tagEnhancedService;
    }

    // ==================== 标签组管理 ====================

    @GetMapping("/groups")
    public Result<List<TagGroupDTO>> listGroups() {
        return Result.success(tagEnhancedService.getAllGroups());
    }

    @GetMapping("/groups/{id}")
    public Result<TagGroup> getGroup(@PathVariable Long id) {
        return Result.success(tagEnhancedService.getGroupById(id));
    }

    @PostMapping("/groups")
    @LogOperation(module = "标签管理", action = "新增", description = "新增标签组")
    public Result<TagGroup> createGroup(@RequestBody TagGroup group) {
        return Result.success("标签组创建成功", tagEnhancedService.saveGroup(group));
    }

    @PutMapping("/groups/{id}")
    @LogOperation(module = "标签管理", action = "编辑", description = "编辑标签组")
    public Result<TagGroup> updateGroup(@PathVariable Long id, @RequestBody TagGroup group) {
        TagGroup updated = tagEnhancedService.updateGroup(id, group);
        if (updated != null) return Result.success("更新成功", updated);
        return Result.error("标签组不存在");
    }

    @DeleteMapping("/groups/{id}")
    @LogOperation(module = "标签管理", action = "删除", description = "删除标签组")
    public Result<Void> deleteGroup(@PathVariable Long id) {
        tagEnhancedService.deleteGroup(id);
        return Result.success("删除成功", null);
    }

    // ==================== 批量操作 ====================

    @PostMapping("/batch-create")
    @LogOperation(module = "标签管理", action = "批量新增", description = "批量创建标签")
    public Result<List<Tag>> batchCreate(@RequestBody TagBatchCreateRequest request) {
        List<Tag> created = tagEnhancedService.batchCreate(request);
        return Result.success("成功创建 " + created.size() + " 个标签", created);
    }

    @PutMapping("/batch-update")
    @LogOperation(module = "标签管理", action = "批量编辑", description = "批量编辑标签")
    public Result<List<Tag>> batchUpdate(@RequestBody TagBatchUpdateRequest request) {
        List<Tag> updated = tagEnhancedService.batchUpdate(request);
        return Result.success("成功更新 " + updated.size() + " 个标签", updated);
    }

    @DeleteMapping("/batch-delete")
    @LogOperation(module = "标签管理", action = "批量删除", description = "批量删除标签")
    public Result<Map<String, Object>> batchDelete(@RequestBody BatchOperationRequest request) {
        Map<String, Object> result = tagEnhancedService.batchDelete(request.getIds());
        return Result.success("批量删除完成", result);
    }

    // ==================== 标签合并与冲突检测 ====================

    @PostMapping("/merge/check")
    public Result<Map<String, Object>> checkMergeConflicts(@RequestBody TagMergeRequest request) {
        return Result.success(tagEnhancedService.detectMergeConflicts(request));
    }

    @PostMapping("/merge")
    @LogOperation(module = "标签管理", action = "合并", description = "合并标签")
    public Result<Map<String, Object>> mergeTags(@RequestBody TagMergeRequest request) {
        Map<String, Object> result = tagEnhancedService.mergeTags(request);
        if (Boolean.TRUE.equals(result.get("success"))) {
            return Result.success((String) result.get("message"), result);
        }
        return Result.error((String) result.get("message"));
    }

    // ==================== 智能推荐 ====================

    @PostMapping("/recommend")
    public Result<List<TagBriefDTO>> recommendTags(@RequestBody TagRecommendRequest request) {
        return Result.success(tagEnhancedService.recommendTags(request));
    }

    // ==================== 冲突检测工具 ====================

    @GetMapping("/check-name")
    public Result<Boolean> checkNameConflict(@RequestParam String name,
                                              @RequestParam(required = false) Long excludeId) {
        return Result.success(tagEnhancedService.isNameConflict(name, excludeId));
    }
}
