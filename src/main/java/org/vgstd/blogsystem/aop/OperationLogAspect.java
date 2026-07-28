package org.vgstd.blogsystem.aop;

import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.*;
import org.vgstd.blogsystem.entity.OperationLog;
import org.vgstd.blogsystem.service.OperationLogService;
import java.time.LocalDateTime;

@Aspect
@Component
public class OperationLogAspect {

    private final OperationLogService operationLogService;

    public OperationLogAspect(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @Around("@annotation(logOperation)")
    public Object around(ProceedingJoinPoint joinPoint, LogOperation logOperation) throws Throwable {
        long startTime = System.currentTimeMillis();
        Object result = null;
        String status = "SUCCESS";
        String errorMessage = null;
        try {
            result = joinPoint.proceed();
            return result;
        } catch (Throwable e) {
            status = "FAIL";
            errorMessage = e.getClass().getSimpleName() + ": " + e.getMessage();
            if (errorMessage.length() > 1000) {
                errorMessage = errorMessage.substring(0, 1000);
            }
            throw e;
        } finally {
            long executionTime = System.currentTimeMillis() - startTime;
            saveLog(joinPoint, logOperation, status, executionTime, errorMessage);
        }
    }

    private void saveLog(ProceedingJoinPoint joinPoint, LogOperation logOperation, String status, long executionTime, String errorMessage) {
        try {
            RequestAttributes ra = RequestContextHolder.getRequestAttributes();
            if (ra == null) return;
            HttpServletRequest request = ((ServletRequestAttributes) ra).getRequest();

            OperationLog log = new OperationLog();
            log.setModule(logOperation.module());
            log.setAction(logOperation.action());
            log.setDescription(logOperation.description());
            log.setRequestMethod(request.getMethod());
            log.setRequestUrl(request.getRequestURI());
            log.setIp(getClientIp(request));

            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            log.setMethodName(signature.getDeclaringTypeName() + "." + signature.getName());

            // Try to extract operator info from session/header
            String operatorId = request.getHeader("X-Operator-Id");
            String operatorName = request.getHeader("X-Operator-Name");
            if (operatorId != null) log.setOperatorId(Long.parseLong(operatorId));
            if (operatorName != null) log.setOperatorName(operatorName);

            log.setExecutionTime(executionTime);
            log.setStatus(status);
            log.setErrorMessage(errorMessage);
            log.setCreateTime(LocalDateTime.now());

            operationLogService.save(log);
        } catch (Exception ignored) {
        }
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }
}
