
package com.berberapp.security;

import java.io.IOException;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import com.berberapp.exception.ApiErrorResponse;

import tools.jackson.databind.ObjectMapper;

@Component
public class SecurityErrorWriter {

    private final ObjectMapper objectMapper;
    private com.berberapp.service.SecurityAuditReporter auditReporter;

    @org.springframework.beans.factory.annotation.Autowired
    public void setAuditReporter(com.berberapp.service.SecurityAuditReporter auditReporter) {
        this.auditReporter = auditReporter;
    }

    public SecurityErrorWriter(
            ObjectMapper objectMapper) {

        this.objectMapper = objectMapper;
    }

    public void write(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpStatus status,
            String code,
            String message)
            throws IOException {

        if (response.isCommitted()) {
            return;
        }

        if (status == HttpStatus.TOO_MANY_REQUESTS
                && "RATE_LIMIT_EXCEEDED".equals(code)
                && auditReporter != null) {
            auditReporter.report(com.berberapp.enums.AuditAction.RATE_LIMIT_EXCEEDED,
                "RATE_LIMIT_EXCEEDED");
        }

        ApiErrorResponse errorResponse =
            new ApiErrorResponse(
                status.value(),
                status.getReasonPhrase(),
                code,
                message,
                request.getRequestURI(),
                Map.of());

        response.setStatus(status.value());

        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Pragma", "no-cache");

        response.setContentType(
            MediaType.APPLICATION_JSON_VALUE);

        response.setCharacterEncoding("UTF-8");

        response.getWriter().write(
            objectMapper.writeValueAsString(
                errorResponse));
    }
}
