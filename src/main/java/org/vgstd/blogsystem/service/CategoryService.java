package org.vgstd.blogsystem.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vgstd.blogsystem.entity.Category;
import org.vgstd.blogsystem.repository.ArticleRepository;
import org.vgstd.blogsystem.repository.CategoryRepository;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ArticleRepository articleRepository;

    public CategoryService(CategoryRepository categoryRepository, ArticleRepository articleRepository) {
        this.categoryRepository = categoryRepository;
        this.articleRepository = articleRepository;
    }

    public List<Category> getTree() {
        List<Category> all = categoryRepository.findAllByOrderBySortOrderAsc();
        // 填充每个分类的文章数
        for (Category c : all) {
            c.setArticleCount(articleRepository.countByCategoryId(c.getId()));
        }
        Map<Long, Category> map = all.stream().collect(Collectors.toMap(Category::getId, c -> c));
        List<Category> roots = new ArrayList<>();
        for (Category c : all) {
            c.setChildren(new ArrayList<>());
            if (c.getParentId() == null || c.getParentId() == 0) {
                roots.add(c);
            } else {
                Category parent = map.get(c.getParentId());
                if (parent != null) {
                    parent.getChildren().add(c);
                }
            }
        }
        return roots;
    }

    public List<Category> getAll() {
        List<Category> all = categoryRepository.findAllByOrderBySortOrderAsc();
        // 填充每个分类的文章数
        for (Category c : all) {
            c.setArticleCount(articleRepository.countByCategoryId(c.getId()));
        }
        return all;
    }

    public Category getById(Long id) {
        return categoryRepository.findById(id).orElse(null);
    }

    @Transactional
    public Category save(Category category) {
        if (category.getParentId() == null) category.setParentId(0L);
        return categoryRepository.save(category);
    }

    @Transactional
    public Category update(Category category) {
        Category existing = categoryRepository.findById(category.getId()).orElse(null);
        if (existing == null) return null;
        existing.setName(category.getName());
        existing.setParentId(category.getParentId());
        existing.setSortOrder(category.getSortOrder());
        return categoryRepository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        categoryRepository.deleteById(id);
    }
}
