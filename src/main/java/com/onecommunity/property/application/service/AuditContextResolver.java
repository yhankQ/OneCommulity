package com.onecommunity.property.application.service;

import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Component
public class AuditContextResolver {

    public String traceId() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return UUID.randomUUID().toString().replace("-", "");
        }
        String traceId = trim(request.getHeader("X-Trace-Id"));
        if (traceId != null) {
            return traceId;
        }
        return UUID.randomUUID().toString().replace("-", "");
    }

    public String ipAddress() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return null;
        }
        String xff = trim(request.getHeader("X-Forwarded-For"));
        if (xff != null && xff.contains(",")) {
            return xff.split(",")[0].trim();
        }
        if (xff != null) {
            return xff;
        }
        return trim(request.getRemoteAddr());
    }

    public String userAgent() {
        HttpServletRequest request = currentRequest();
        return request == null ? null : trim(request.getHeader("User-Agent"));
    }

    public String requestPath() {
        HttpServletRequest request = currentRequest();
        return request == null ? null : trim(request.getRequestURI());
    }

    public String requestMethod() {
        HttpServletRequest request = currentRequest();
        return request == null ? null : trim(request.getMethod());
    }

    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes == null ? null : attributes.getRequest();
    }

    private static String trim(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
