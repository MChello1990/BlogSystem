package org.vgstd.blogsystem.controller;

import org.springframework.web.bind.annotation.*;
import org.vgstd.blogsystem.aop.LogOperation;
import org.vgstd.blogsystem.common.Result;
import org.vgstd.blogsystem.entity.Tag;
import org.vgstd.blogsystem.service.TagService;
import java.util.List;

@RestController
@RequestMapping("/api/tag")
public class TagController {

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    @GetMapping
    public Result<List<Tag>> list() {
        return Result.success(tagService.getAll());
    }

    @GetMapping("/{id}")
    public Result<Tag> getById(@PathVariable Long id) {
        return Result.success(tagService.getById(id));
    }

    @PostMapping
    @LogOperation(module = "标签管理", action = "新增", description = "新增标签")
    public Result<Tag> save(@RequestBody Tag tag) {
        return Result.success("新增成功", tagService.save(tag));
    }

    @PutMapping("/{id}")
    @LogOperation(module = "标签管理", action = "编辑", description = "编辑标签")
    public Result<Tag> update(@PathVariable Long id, @RequestBody Tag tag) {
        tag.setId(id);
        Tag updated = tagService.update(tag);
        if (updated != null) {
            return Result.success("更新成功", updated);
        }
        return Result.error("标签不存在");
    }

    @DeleteMapping("/{id}")
    @LogOperation(module = "标签管理", action = "删除", description = "删除标签")
    public Result<Void> delete(@PathVariable Long id) {
        tagService.delete(id);
        return Result.success("删除成功", null);
    }
}
