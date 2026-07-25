package org.vgstd.blogsystem.controller;

import org.springframework.web.bind.annotation.*;
import org.vgstd.blogsystem.aop.LogOperation;
import org.vgstd.blogsystem.common.Result;
import org.vgstd.blogsystem.entity.Category;
import org.vgstd.blogsystem.service.CategoryService;
import java.util.List;

@RestController
@RequestMapping("/api/category")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/tree")
    public Result<List<Category>> tree() {
        return Result.success(categoryService.getTree());
    }

    @GetMapping
    public Result<List<Category>> list() {
        return Result.success(categoryService.getAll());
    }

    @GetMapping("/{id}")
    public Result<Category> getById(@PathVariable Long id) {
        return Result.success(categoryService.getById(id));
    }

    @PostMapping
    @LogOperation(module = "分类管理", action = "新增", description = "新增分类")
    public Result<Category> save(@RequestBody Category category) {
        return Result.success("新增成功", categoryService.save(category));
    }

    @PutMapping("/{id}")
    @LogOperation(module = "分类管理", action = "编辑", description = "编辑分类")
    public Result<Category> update(@PathVariable Long id, @RequestBody Category category) {
        category.setId(id);
        Category updated = categoryService.update(category);
        if (updated != null) {
            return Result.success("更新成功", updated);
        }
        return Result.error("分类不存在");
    }

    @DeleteMapping("/{id}")
    @LogOperation(module = "分类管理", action = "删除", description = "删除分类")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return Result.success("删除成功", null);
    }
}
