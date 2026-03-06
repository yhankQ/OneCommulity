package com.onecommunity.property.infrastructure.perf;

import com.onecommunity.property.application.service.AdminPerfService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AdminPerfApiInterceptor implements HandlerInterceptor {

    private static final String ATTR_START = "oc.admin.perf.start";

    private final AdminPerfService adminPerfService;

    public AdminPerfApiInterceptor(AdminPerfService adminPerfService) {
        this.adminPerfService = adminPerfService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(ATTR_START, System.currentTimeMillis());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        Object startObj = request.getAttribute(ATTR_START);
        long start = startObj instanceof Long ? (Long) startObj : System.currentTimeMillis();
        long duration = Math.max(System.currentTimeMillis() - start, 0L);
        Long operatorId = parseLong(request.getHeader("X-Operator-Id"));
        String errorMessage = ex == null ? null : ex.getMessage();
        adminPerfService.recordApi(
            request.getRequestURI(),
            request.getMethod(),
            response.getStatus(),
            duration,
            operatorId,
            request.getHeader("X-Trace-Id"),
            errorMessage
        );
    }

    private Long parseLong(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (Exception ex) {
            return null;
        }
    }
}
