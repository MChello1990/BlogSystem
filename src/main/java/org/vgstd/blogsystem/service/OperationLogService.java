package org.vgstd.blogsystem.service;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vgstd.blogsystem.common.PageQuery;
import org.vgstd.blogsystem.entity.OperationLog;
import org.vgstd.blogsystem.repository.OperationLogRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class OperationLogService {

    private final OperationLogRepository operationLogRepository;

    public OperationLogService(OperationLogRepository operationLogRepository) {
        this.operationLogRepository = operationLogRepository;
    }

    @Transactional
    public void save(OperationLog log) {
        operationLogRepository.save(log);
    }

    public Map<String, Object> getPage(PageQuery req, String module, String action, String startDate, String endDate) {
        Specification<OperationLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (module != null && !module.isEmpty()) {
                predicates.add(cb.equal(root.get("module"), module));
            }
            if (action != null && !action.isEmpty()) {
                predicates.add(cb.equal(root.get("action"), action));
            }
            if (req.getKeyword() != null && !req.getKeyword().isEmpty()) {
                String kw = "%" + req.getKeyword() + "%";
                predicates.add(cb.or(
                        cb.like(root.get("description"), kw),
                        cb.like(root.get("operatorName"), kw)
                ));
            }
            if (startDate != null && !startDate.isEmpty()) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createTime"),
                        LocalDateTime.parse(startDate + "T00:00:00")));
            }
            if (endDate != null && !endDate.isEmpty()) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createTime"),
                        LocalDateTime.parse(endDate + "T23:59:59")));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Pageable pageable = PageRequest.of(req.getPage() - 1, req.getSize(),
                Sort.by(Sort.Direction.DESC, "createTime"));
        Page<OperationLog> page = operationLogRepository.findAll(spec, pageable);
        Map<String, Object> result = new HashMap<>();
        result.put("list", page.getContent());
        result.put("total", page.getTotalElements());
        return result;
    }

    public OperationLog getById(Long id) {
        return operationLogRepository.findById(id).orElse(null);
    }

    /**
     * 获取操作日志统计数据
     */
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();

        // 总数和状态分布
        stats.put("total", operationLogRepository.count());
        stats.put("successCount", operationLogRepository.countByStatus("SUCCESS"));
        stats.put("failCount", operationLogRepository.countByStatus("FAIL"));

        // 按模块统计
        List<Object[]> moduleStats = operationLogRepository.countByModuleGroup();
        List<Map<String, Object>> moduleList = new ArrayList<>();
        for (Object[] row : moduleStats) {
            Map<String, Object> item = new HashMap<>();
            item.put("module", row[0]);
            item.put("count", row[1]);
            moduleList.add(item);
        }
        stats.put("moduleStats", moduleList);

        // 按操作类型统计
        List<Object[]> actionStats = operationLogRepository.countByActionGroup();
        List<Map<String, Object>> actionList = new ArrayList<>();
        for (Object[] row : actionStats) {
            Map<String, Object> item = new HashMap<>();
            item.put("action", row[0]);
            item.put("count", row[1]);
            actionList.add(item);
        }
        stats.put("actionStats", actionList);

        // 今日统计
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        stats.put("todayCount", operationLogRepository.countSince(todayStart));
        Double avgTime = operationLogRepository.avgExecutionTimeSince(todayStart);
        stats.put("todayAvgExecutionTime", avgTime != null ? Math.round(avgTime * 100.0) / 100.0 : 0);

        // 最近7天
        LocalDateTime weekAgo = LocalDate.now().minusDays(7).atStartOfDay();
        stats.put("weekCount", operationLogRepository.countSince(weekAgo));

        return stats;
    }

    /**
     * 清理旧日志
     * @param days 保留最近N天的日志
     * @return 删除的日志数量
     */
    @Transactional
    public int cleanOldLogs(int days) {
        LocalDateTime before = LocalDate.now().minusDays(days).atStartOfDay();
        return operationLogRepository.deleteByCreateTimeBefore(before);
    }

    /**
     * 导出日志为CSV格式
     */
    public String exportCsv(String module, String startDate, String endDate) {
        PageQuery req = new PageQuery();
        req.setPage(1);
        req.setSize(10000); // 最多导出10000条
        Map<String, Object> pageResult = getPage(req, module, null, startDate, endDate);
        @SuppressWarnings("unchecked")
        List<OperationLog> logs = (List<OperationLog>) pageResult.get("list");

        StringBuilder sb = new StringBuilder();
        sb.append("﻿"); // BOM for Excel UTF-8
        sb.append("ID,模块,操作,描述,操作人,IP,请求方式,请求URL,方法名,耗时(ms),状态,错误信息,时间\n");
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (OperationLog log : logs) {
            sb.append(log.getId()).append(",");
            sb.append(escapeCsv(log.getModule())).append(",");
            sb.append(escapeCsv(log.getAction())).append(",");
            sb.append(escapeCsv(log.getDescription())).append(",");
            sb.append(escapeCsv(log.getOperatorName())).append(",");
            sb.append(escapeCsv(log.getIp())).append(",");
            sb.append(escapeCsv(log.getRequestMethod())).append(",");
            sb.append(escapeCsv(log.getRequestUrl())).append(",");
            sb.append(escapeCsv(log.getMethodName())).append(",");
            sb.append(log.getExecutionTime()).append(",");
            sb.append(log.getStatus()).append(",");
            sb.append(escapeCsv(log.getErrorMessage())).append(",");
            sb.append(log.getCreateTime() != null ? log.getCreateTime().format(fmt) : "").append("\n");
        }
        return sb.toString();
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
