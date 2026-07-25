package org.vgstd.blogsystem.service;

import org.springframework.stereotype.Service;
import org.vgstd.blogsystem.entity.Tag;
import org.vgstd.blogsystem.repository.ArticleTagRepository;
import org.vgstd.blogsystem.repository.TagRepository;
import java.util.*;

@Service
public class TagService {

    private final TagRepository tagRepository;
    private final ArticleTagRepository articleTagRepository;

    public TagService(TagRepository tagRepository, ArticleTagRepository articleTagRepository) {
        this.tagRepository = tagRepository;
        this.articleTagRepository = articleTagRepository;
    }

    public List<Tag> getAll() {
        return tagRepository.findAll();
    }

    public Tag getById(Long id) {
        return tagRepository.findById(id).orElse(null);
    }

    public Tag save(Tag tag) {
        return tagRepository.save(tag);
    }

    public Tag update(Tag tag) {
        Tag existing = tagRepository.findById(tag.getId()).orElse(null);
        if (existing == null) return null;
        existing.setName(tag.getName());
        existing.setColor(tag.getColor());
        return tagRepository.save(existing);
    }

    public void delete(Long id) {
        tagRepository.deleteById(id);
    }

    public void updateArticleCount(Long tagId) {
        int count = articleTagRepository.countByTagId(tagId);
        tagRepository.findById(tagId).ifPresent(tag -> {
            tag.setArticleCount(count);
            tagRepository.save(tag);
        });
    }
}
