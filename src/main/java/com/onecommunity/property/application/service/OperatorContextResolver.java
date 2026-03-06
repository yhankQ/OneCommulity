package com.onecommunity.property.application.service;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Component
public class OperatorContextResolver {

    public Long actorId() {
        String header = readHeader("X-Operator-Id");
        if (header == null) {
            return null;
        }
        try {
            long parsed = Long.parseLong(header.trim());
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    public String actorName() {
        String header = readHeader("X-Operator-Name");
        if (header == null) {
            return null;
        }
        try {
            return URLDecoder.decode(header, StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            return header;
        }
    }

    public String actorRole() {
        return readHeader("X-Operator-Role");
    }

    private String readHeader(String name) {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return null;
        }
        String value = request.getHeader(name);
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes == null ? null : attributes.getRequest();
    }
}
