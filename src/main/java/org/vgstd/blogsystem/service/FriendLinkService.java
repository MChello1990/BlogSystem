package org.vgstd.blogsystem.service;

import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vgstd.blogsystem.common.PageQuery;
import org.vgstd.blogsystem.entity.FriendLink;
import org.vgstd.blogsystem.entity.FriendLinkClickLog;
import org.vgstd.blogsystem.repository.FriendLinkClickLogRepository;
import org.vgstd.blogsystem.repository.FriendLinkRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class FriendLinkService {

    private final FriendLinkRepository friendLinkRepository;
    private final FriendLinkClickLogRepository clickLogRepository;

    public FriendLinkService(FriendLinkRepository friendLinkRepository,
                             FriendLinkClickLogRepository clickLogRepository) {
        this.friendLinkRepository = friendLinkRepository;
        this.clickLogRepository = clickLogRepository;
    }

    public Map<String, Object> getPage(PageQuery req) {
        Pageable pageable = PageRequest.of(req.getPage() - 1, req.getSize(),
                Sort.by(Sort.Direction.ASC, "sortOrder"));
        Page<FriendLink> page;
        if (req.getKeyword() != null && !req.getKeyword().isEmpty()) {
            page = friendLinkRepository.findAll(pageable);
            List<FriendLink> filtered = friendLinkRepository
                    .findByNameContainingOrDescriptionContaining(req.getKeyword(), req.getKeyword());
            Map<String, Object> result = new HashMap<>();
            result.put("list", filtered);
            result.put("total", (long) filtered.size());
            return result;
        } else {
            page = friendLinkRepository.findAll(pageable);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("list", page.getContent());
        result.put("total", page.getTotalElements());
        return result;
    }

    public List<FriendLink> getAll() {
        return friendLinkRepository.findAllByOrderBySortOrderAsc();
    }

    public List<FriendLink> getActiveLinks() {
        return friendLinkRepository.findByStatusOrderBySortOrderAsc("ACTIVE");
    }

    public FriendLink getById(Long id) {
        return friendLinkRepository.findById(id).orElse(null);
    }

    @Transactional
    public FriendLink save(FriendLink link) {
        if (link.getClickCount() == null) link.setClickCount(0L);
        return friendLinkRepository.save(link);
    }

    @Transactional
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

    @Transactional
    public void delete(Long id) {
        friendLinkRepository.deleteById(id);
    }

    /**
     * 点击追踪 - 记录点击日志、增加计数、更新最后点击时间
     */
    @Transactional
    public String clickAndGetUrl(Long id, String ip) {
        friendLinkRepository.incrementClickCount(id);
        FriendLink link = friendLinkRepository.findById(id).orElse(null);
        if (link != null) {
            // 更新最后点击时间
            link.setLastClickTime(LocalDateTime.now());
            friendLinkRepository.save(link);

            // 写入点击日志
            FriendLinkClickLog clickLog = new FriendLinkClickLog();
            clickLog.setLinkId(link.getId());
            clickLog.setLinkName(link.getName());
            clickLog.setIp(ip);
            clickLog.setCreateTime(LocalDateTime.now());
            clickLogRepository.save(clickLog);

            return link.getUrl();
        }
        return null;
    }

    /**
     * 获取增强的统计数据（含时间维度）
     */
    public Map<String, Object> getStatistics() {
        List<FriendLink> all = friendLinkRepository.findAll();
        Map<String, Object> stats = new HashMap<>();
        stats.put("total", all.size());
        stats.put("active", all.stream().filter(l -> "ACTIVE".equals(l.getStatus())).count());
        stats.put("disabled", all.stream().filter(l -> "DISABLED".equals(l.getStatus())).count());
        stats.put("totalClicks", all.stream().mapToLong(l -> l.getClickCount() != null ? l.getClickCount() : 0).sum());

        // 时间维度统计
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime weekStart = LocalDate.now().minusDays(7).atStartOfDay();
        LocalDateTime monthStart = LocalDate.now().minusDays(30).atStartOfDay();

        stats.put("todayClicks", clickLogRepository.countByCreateTimeAfter(todayStart));
        stats.put("weekClicks", clickLogRepository.countByCreateTimeAfter(weekStart));
        stats.put("monthClicks", clickLogRepository.countByCreateTimeAfter(monthStart));

        // 每日点击趋势（最近7天）
        List<Object[]> dailyData = clickLogRepository.countDailyClicksSince(weekStart);
        List<Map<String, Object>> dailyTrend = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        for (Object[] row : dailyData) {
            Map<String, Object> item = new HashMap<>();
            item.put("date", row[0] != null ? row[0].toString().substring(5) : ""); // MM-dd
            item.put("count", row[1]);
            dailyTrend.add(item);
        }
        stats.put("dailyTrend", dailyTrend);

        // 点击排行 Top5（近30天）
        List<Object[]> topData = clickLogRepository.findTopClickedLinksSince(monthStart);
        List<Map<String, Object>> topLinks = new ArrayList<>();
        for (Object[] row : topData) {
            Map<String, Object> item = new HashMap<>();
            item.put("linkId", row[0]);
            item.put("linkName", row[1]);
            item.put("count", row[2]);
            topLinks.add(item);
        }
        stats.put("topLinks", topLinks);

        return stats;
    }

    /**
     * 获取最近的点击日志
     */
    public List<FriendLinkClickLog> getRecentClickLogs(int limit) {
        return clickLogRepository.findTop20ByOrderByCreateTimeDesc()
                .stream().limit(limit).toList();
    }
}
