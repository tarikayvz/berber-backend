
package com.berberapp.security;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

import org.springframework.stereotype.Component;

@Component
public class CustomAccessDeniedHandler
        implements AccessDeniedHandler {

    private com.berberapp.service.SecurityAuditReporter auditReporter;
    @org.springframework.beans.factory.annotation.Autowired
    public void setAuditReporter(com.berberapp.service.SecurityAuditReporter auditReporter) {
        this.auditReporter = auditReporter;
    }

    private final SecurityErrorWriter
        securityErrorWriter;

    public CustomAccessDeniedHandler(
            SecurityErrorWriter securityErrorWriter) {

        this.securityErrorWriter =
            securityErrorWriter;
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception)
            throws IOException {

        if (auditReporter != null) auditReporter.report(
            com.berberapp.enums.AuditAction.ACCESS_DENIED, "FORBIDDEN");
        securityErrorWriter.write(
            request,
            response,
            HttpStatus.FORBIDDEN,
            "FORBIDDEN",
            "Bu islemi gerceklestirmek icin yetkiniz yok");
    }
}
