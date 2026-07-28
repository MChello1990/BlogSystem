package org.vgstd.blogsystem.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.vgstd.blogsystem.common.Result;
import org.vgstd.blogsystem.entity.OperationLog;
import org.vgstd.blogsystem.service.OperationLogService;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@RestController
@RequestMapping("/api/operation-log")
public class OperationLogController {

    private final OperationLogService operationLogService;

    public OperationLogController(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        org.vgstd.blogsystem.common.PageQuery req = new org.vgstd.blogsystem.common.PageQuery();
        req.setPage(page);
        req.setSize(size);
        req.setKeyword(keyword);
        return Result.success(operationLogService.getPage(req, module, action, startDate, endDate));
    }

    @GetMapping("/{id}")
    public Result<OperationLog> getById(@PathVariable Long id) {
        return Result.success(operationLogService.getById(id));
    }

    /**
     * 获取操作日志统计数据
     */
    @GetMapping("/statistics")
    public Result<Map<String, Object>> statistics() {
        return Result.success(operationLogService.getStatistics());
    }

    /**
     * 清理旧日志
     */
    @DeleteMapping("/clean")
    public Result<Map<String, Object>> clean(@RequestParam(defaultValue = "90") int days) {
        int deleted = operationLogService.cleanOldLogs(days);
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("deletedCount", deleted);
        result.put("days", days);
        return Result.success("成功清理 " + deleted + " 条日志", result);
    }

    /**
     * 导出日志为CSV
     */
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        String csv = operationLogService.exportCsv(module, startDate, endDate);
        byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);
        String filename = "operation-log-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(bytes);
    }
}
