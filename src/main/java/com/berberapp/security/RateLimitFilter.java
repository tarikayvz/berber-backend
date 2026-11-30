package com.berberapp.security;

import java.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import com.berberapp.config.RateLimitProperties;
import com.berberapp.config.RateLimitProperties.Limit;
import com.berberapp.service.RateLimitService;

public class RateLimitFilter extends OncePerRequestFilter {
    private final RateLimitProperties properties;
    private final RateLimitService service;
    private final SecurityErrorWriter errors;
    private final boolean userPhase;
    private record Rule(String name, Limit limit) {}

    public RateLimitFilter(RateLimitProperties properties, RateLimitService service,
                           SecurityErrorWriter errors, boolean userPhase) {
        this.properties = properties;
        this.service = service;
        this.errors = errors;
        this.userPhase = userPhase;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !properties.enabled() || !path(request).startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String identity;
        if (userPhase) {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()
                    || !(auth.getPrincipal() instanceof AuthenticatedUserPrincipal principal)) {
                chain.doFilter(request, response);
                return;
            }
            identity = "user:" + principal.getUserId();
        } else {
            identity = "ip:" + request.getRemoteAddr();
        }
        Rule rule = specificRule(request);
        if (!allow(identity, new Rule("general", properties.general()), request, response)) return;
        if (rule != null && !allow(identity, rule, request, response)) return;
        chain.doFilter(request, response);
    }

    private boolean allow(String identity, Rule rule, HttpServletRequest request,
                          HttpServletResponse response) throws IOException {
        var decision = service.consume(identity, rule.name(), rule.limit());
        if (decision.allowed()) return true;
        response.setHeader("Retry-After", Long.toString(decision.retryAfterSeconds()));
        errors.write(request, response, HttpStatus.TOO_MANY_REQUESTS,
            "RATE_LIMIT_EXCEEDED", "Cok fazla istek gonderildi.");
        return false;
    }

    private String path(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    private Rule specificRule(HttpServletRequest request) {
        String path = path(request);
        String method = request.getMethod();
        if ("POST".equals(method)) {
            return switch (path) {
                case "/api/auth/login" -> new Rule("login", properties.login());
                case "/api/auth/register" -> new Rule("register", properties.register());
                case "/api/auth/refresh" -> new Rule("refresh", properties.refresh());
                case "/api/auth/logout", "/api/auth/logout-all" -> new Rule("logout", properties.logout());
                case "/api/customer/appointments" -> new Rule("appointment", properties.appointment());
                default -> null;
            };
        }
        if ("PATCH".equals(method) && (path.equals("/api/auth/change-password")
                || path.equals("/api/employee/change-password")
                || path.matches("/api/owner/employees/[^/]+/account/reset-password"))) {
            return new Rule("password", properties.password());
        }
        return null;
    }
}
