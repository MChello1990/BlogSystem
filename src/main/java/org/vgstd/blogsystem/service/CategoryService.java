package org.vgstd.blogsystem.service;

import org.springframework.stereotype.Service;
import org.vgstd.blogsystem.entity.Category;
import org.vgstd.blogsystem.repository.CategoryRepository;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<Category> getTree() {
        List<Category> all = categoryRepository.findAllByOrderBySortOrderAsc();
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
        return categoryRepository.findAllByOrderBySortOrderAsc();
    }

    public Category getById(Long id) {
        return categoryRepository.findById(id).orElse(null);
    }

    public Category save(Category category) {
        if (category.getParentId() == null) category.setParentId(0L);
        return categoryRepository.save(category);
    }

    public Category update(Category category) {
        Category existing = categoryRepository.findById(category.getId()).orElse(null);
        if (existing == null) return null;
        existing.setName(category.getName());
        existing.setParentId(category.getParentId());
        existing.setSortOrder(category.getSortOrder());
        return categoryRepository.save(existing);
    }

    public void delete(Long id) {
        categoryRepository.deleteById(id);
    }
}
