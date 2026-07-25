package org.vgstd.blogsystem.service;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.vgstd.blogsystem.common.PageQuery;
import org.vgstd.blogsystem.entity.OperationLog;
import org.vgstd.blogsystem.repository.OperationLogRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class OperationLogService {

    private final OperationLogRepository operationLogRepository;

    public OperationLogService(OperationLogRepository operationLogRepository) {
        this.operationLogRepository = operationLogRepository;
    }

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
}
