package com.onecommunity.property.infrastructure.perf;

import com.onecommunity.property.application.service.AdminPerfService;
import com.onecommunity.property.application.service.AuditContextResolver;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class RepositoryPerfAspect {

    private final AdminPerfService adminPerfService;
    private final AuditContextResolver auditContextResolver;

    public RepositoryPerfAspect(@Lazy AdminPerfService adminPerfService, AuditContextResolver auditContextResolver) {
        this.adminPerfService = adminPerfService;
        this.auditContextResolver = auditContextResolver;
    }

    @Around("execution(* com.onecommunity.property.repository..*(..))")
    public Object aroundRepository(ProceedingJoinPoint pjp) throws Throwable {
        String className = pjp.getSignature().getDeclaringTypeName();
        if (className.contains("PerfApiLogRepository")
            || className.contains("PerfSqlLogRepository")
            || className.contains("PerfMinuteAggRepository")) {
            return pjp.proceed();
        }

        long start = System.currentTimeMillis();
        boolean success = true;
        Throwable error = null;
        String requestPath = auditContextResolver.requestPath();
        try {
            return pjp.proceed();
        } catch (Throwable ex) {
            success = false;
            error = ex;
            throw ex;
        } finally {
            if (requestPath != null && requestPath.startsWith("/api/admin/")) {
                long elapsed = Math.max(System.currentTimeMillis() - start, 0L);
                MethodSignature signature = (MethodSignature) pjp.getSignature();
                String method = signature.getMethod().getName();
                String sqlType = resolveSqlType(method);
                String template = signature.getDeclaringType().getSimpleName() + "." + method;
                adminPerfService.recordSql(
                    template,
                    sqlType,
                    elapsed,
                    success,
                    auditContextResolver.traceId(),
                    requestPath,
                    error == null ? null : error.getMessage()
                );
            }
        }
    }

    private String resolveSqlType(String method) {
        String name = method == null ? "" : method.toLowerCase();
        if (name.startsWith("find") || name.startsWith("get") || name.startsWith("list") || name.startsWith("count")
            || name.startsWith("exists")) {
            return "SELECT";
        }
        if (name.startsWith("delete") || name.startsWith("remove")) {
            return "DELETE";
        }
        if (name.startsWith("update") || name.startsWith("patch")) {
            return "UPDATE";
        }
        if (name.startsWith("save") || name.startsWith("insert") || name.startsWith("create")) {
            return "INSERT";
        }
        return "UNKNOWN";
    }
}
