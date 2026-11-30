
package com.berberapp.security;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import org.springframework.stereotype.Component;

@Component
public class CustomAuthenticationEntryPoint
        implements AuthenticationEntryPoint {

    private com.berberapp.service.SecurityAuditReporter auditReporter;
    @org.springframework.beans.factory.annotation.Autowired
    public void setAuditReporter(com.berberapp.service.SecurityAuditReporter auditReporter) {
        this.auditReporter = auditReporter;
    }

    private final SecurityErrorWriter
        securityErrorWriter;

    public CustomAuthenticationEntryPoint(
            SecurityErrorWriter securityErrorWriter) {

        this.securityErrorWriter =
            securityErrorWriter;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception)
            throws IOException {

        response.setHeader(
            "WWW-Authenticate",
            "Bearer");

        if (auditReporter != null) auditReporter.report(
            com.berberapp.enums.AuditAction.ACCESS_DENIED, "UNAUTHORIZED");
        securityErrorWriter.write(
            request,
            response,
            HttpStatus.UNAUTHORIZED,
            "UNAUTHORIZED",
            "Kimlik dogrulamasi gerekli veya token gecersiz");
    }
}
