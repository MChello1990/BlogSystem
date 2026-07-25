package org.vgstd.blogsystem.controller;

import org.springframework.web.bind.annotation.*;
import org.vgstd.blogsystem.aop.LogOperation;
import org.vgstd.blogsystem.common.Result;
import org.vgstd.blogsystem.dto.*;
import org.vgstd.blogsystem.entity.Category;
import org.vgstd.blogsystem.entity.CategoryTagBinding;
import org.vgstd.blogsystem.service.CategoryEnhancedService;
import java.util.List;
import java.util.Map;

/**
 * 分类管理增强控制器
 * 支持：多级树状结构动态调整、拖拽排序、双向绑定与联动筛选、有效性校验与孤立节点清理
 */
@RestController
@RequestMapping("/api/category/enhanced")
public class CategoryEnhancedController {

    private final CategoryEnhancedService categoryEnhancedService;

    public CategoryEnhancedController(CategoryEnhancedService categoryEnhancedService) {
        this.categoryEnhancedService = categoryEnhancedService;
    }

    // ==================== 增强版树状结构 ====================

    @GetMapping("/tree")
    public Result<List<CategoryTreeNode>> enhancedTree() {
        return Result.success(categoryEnhancedService.getEnhancedTree());
    }

    // ==================== 拖拽排序 ====================

    @PutMapping("/sort")
    @LogOperation(module = "分类管理", action = "排序", description = "拖拽排序分类")
    public Result<List<Category>> updateSortOrder(@RequestBody CategorySortRequest request) {
        return Result.success("排序更新成功", categoryEnhancedService.updateSortOrder(request));
    }

    @PutMapping("/move")
    @LogOperation(module = "分类管理", action = "移动", description = "移动分类节点")
    public Result<Category> moveCategory(@RequestBody CategoryMoveRequest request) {
        try {
            Category moved = categoryEnhancedService.moveCategory(request);
            if (moved != null) return Result.success("移动成功", moved);
            return Result.error("分类不存在");
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }

    // ==================== 分类-标签双向绑定与联动筛选 ====================

    @PostMapping("/bind-tags")
    @LogOperation(module = "分类管理", action = "绑定", description = "绑定标签到分类")
    public Result<List<CategoryTagBinding>> bindTags(@RequestBody CategoryTagBindingRequest request) {
        return Result.success("绑定成功", categoryEnhancedService.bindTags(request));
    }

    @GetMapping("/{categoryId}/tags")
    public Result<List<TagBriefDTO>> getBoundTags(@PathVariable Long categoryId) {
        return Result.success(categoryEnhancedService.getBoundTags(categoryId));
    }

    @GetMapping("/by-tag/{tagId}")
    public Result<List<Category>> getCategoriesByTag(@PathVariable Long tagId) {
        return Result.success(categoryEnhancedService.getCategoriesByTag(tagId));
    }

    @GetMapping("/{categoryId}/related-tags")
    public Result<List<TagBriefDTO>> getRelatedTags(@PathVariable Long categoryId) {
        return Result.success(categoryEnhancedService.getRelatedTagsForCategory(categoryId));
    }

    // ==================== 有效性校验 ====================

    @GetMapping("/validate")
    public Result<CategoryValidationResult> validate() {
        return Result.success(categoryEnhancedService.validateAll());
    }

    // ==================== 孤立节点清理 ====================

    @PostMapping("/repair-orphans")
    @LogOperation(module = "分类管理", action = "修复", description = "修复孤立节点")
    public Result<Integer> repairOrphans() {
        int repaired = categoryEnhancedService.repairOrphanNodes();
        return Result.success("修复了 " + repaired + " 个孤立节点", repaired);
    }

    @PostMapping("/clean-empty")
    @LogOperation(module = "分类管理", action = "清理", description = "清理空分类")
    public Result<Map<String, Object>> cleanEmptyCategories(@RequestParam(defaultValue = "true") boolean dryRun) {
        return Result.success(categoryEnhancedService.cleanEmptyCategories(dryRun));
    }
}
