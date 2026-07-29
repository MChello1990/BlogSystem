package org.vgstd.blogsystem.controller;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.vgstd.blogsystem.aop.LogOperation;
import org.vgstd.blogsystem.common.Result;
import org.vgstd.blogsystem.entity.Article;
import org.vgstd.blogsystem.service.ArticleService;
import java.io.File;
import java.io.IOException;
import java.util.*;

@RestController
@RequestMapping("/api/article")
public class ArticleController {

    private final ArticleService articleService;

    @Value("${app.upload.path:./uploads/}")
    private String uploadPath;

    public ArticleController(ArticleService articleService) {
        this.articleService = articleService;
    }

    /**
     * 初始化上传路径：将相对路径解析为绝对路径，避免依赖 JVM 工作目录导致解析到 Tomcat 临时目录。
     */
    @PostConstruct
    public void initUploadPath() {
        File dir = new File(uploadPath);
        if (!dir.isAbsolute()) {
            // 相对路径基于 user.dir（项目根目录）解析
            uploadPath = new File(System.getProperty("user.dir"), uploadPath).getAbsolutePath();
        }
        if (!uploadPath.endsWith(File.separator)) {
            uploadPath += File.separator;
        }
        // 确保上传目录存在
        File uploadDir = new File(uploadPath);
        if (!uploadDir.exists()) {
            uploadDir.mkdirs();
        }
    }

    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long tagId) {
        org.vgstd.blogsystem.common.PageQuery req = new org.vgstd.blogsystem.common.PageQuery();
        req.setPage(page);
        req.setSize(size);
        req.setKeyword(keyword);
        return Result.success(articleService.getPage(req, categoryId, status, tagId));
    }

    @GetMapping("/{id}")
    public Result<Article> getById(@PathVariable Long id) {
        Article article = articleService.getById(id);
        if (article != null) {
            articleService.incrementViewCount(id);
        }
        return Result.success(article);
    }

    @PostMapping
    @LogOperation(module = "文章管理", action = "新增", description = "新增文章")
    public Result<Article> save(@RequestBody Article article) {
        return Result.success("新增成功", articleService.save(article));
    }

    @PutMapping("/{id}")
    @LogOperation(module = "文章管理", action = "编辑", description = "编辑文章")
    public Result<Article> update(@PathVariable Long id, @RequestBody Article article) {
        article.setId(id);
        Article updated = articleService.update(article);
        if (updated != null) {
            return Result.success("更新成功", updated);
        }
        return Result.error("文章不存在");
    }

    @DeleteMapping("/{id}")
    @LogOperation(module = "文章管理", action = "删除", description = "删除文章")
    public Result<Void> delete(@PathVariable Long id) {
        articleService.delete(id);
        return Result.success("删除成功", null);
    }

    @PostMapping("/upload")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file) {
        try {
            File dir = new File(uploadPath);
            if (!dir.exists()) dir.mkdirs();
            String originalName = file.getOriginalFilename();
            String ext = originalName != null && originalName.contains(".") ?
                    originalName.substring(originalName.lastIndexOf(".")) : ".jpg";
            String fileName = UUID.randomUUID() + ext;
            File dest = new File(dir, fileName);
            file.transferTo(dest);
            Map<String, String> data = new HashMap<>();
            data.put("url", "/uploads/" + fileName);
            return Result.success(data);
        } catch (IOException e) {
            return Result.error("上传失败: " + e.getMessage());
        }
    }
}
