package org.vgstd.blogsystem.service;

import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.vgstd.blogsystem.common.PageQuery;
import org.vgstd.blogsystem.entity.FriendLink;
import org.vgstd.blogsystem.repository.FriendLinkRepository;
import java.util.*;

@Service
public class FriendLinkService {

    private final FriendLinkRepository friendLinkRepository;

    public FriendLinkService(FriendLinkRepository friendLinkRepository) {
        this.friendLinkRepository = friendLinkRepository;
    }

    public Map<String, Object> getPage(PageQuery req) {
        Pageable pageable = PageRequest.of(req.getPage() - 1, req.getSize(),
                Sort.by(Sort.Direction.ASC, "sortOrder"));
        Page<FriendLink> page = friendLinkRepository.findAll(pageable);
        Map<String, Object> result = new HashMap<>();
        result.put("list", page.getContent());
        result.put("total", page.getTotalElements());
        return result;
    }

    public List<FriendLink> getAll() {
        return friendLinkRepository.findAllByOrderBySortOrderAsc();
    }

    public FriendLink getById(Long id) {
        return friendLinkRepository.findById(id).orElse(null);
    }

    public FriendLink save(FriendLink link) {
        return friendLinkRepository.save(link);
    }

    public FriendLink update(FriendLink link) {
        FriendLink existing = friendLinkRepository.findById(link.getId()).orElse(null);
        if (existing == null) return null;
        existing.setName(link.getName());
        existing.setUrl(link.getUrl());
        existing.setLogo(link.getLogo());
        existing.setDescription(link.getDescription());
        existing.setSortOrder(link.getSortOrder());
        existing.setStatus(link.getStatus());
        return friendLinkRepository.save(existing);
    }

    public void delete(Long id) {
        friendLinkRepository.deleteById(id);
    }
}
