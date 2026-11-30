package com.berberapp.logging;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class RequestLoggingFilter
        extends OncePerRequestFilter {

    private static final Logger logger =
        LoggerFactory.getLogger(RequestLoggingFilter.class);

    public static final String REQUEST_ID_HEADER =
        "X-Request-ID";

    public static final String REQUEST_ID_ATTRIBUTE =
        "com.berberapp.requestId";

    public static final String MDC_REQUEST_ID =
        "requestId";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String requestId =
            UUID.randomUUID().toString();

        String previousRequestId =
            MDC.get(MDC_REQUEST_ID);

        long startTime = System.nanoTime();

        boolean failed = false;

        request.setAttribute(
            REQUEST_ID_ATTRIBUTE,
            requestId);

        response.setHeader(
            REQUEST_ID_HEADER,
            requestId);

        MDC.put(MDC_REQUEST_ID, requestId);

        try {

            filterChain.doFilter(request, response);

        } catch (IOException
                | ServletException
                | RuntimeException exception) {

            failed = true;

            throw exception;

        } finally {

            try {

                long durationMs =
                    TimeUnit.NANOSECONDS.toMillis(
                        System.nanoTime() - startTime);

                int status = response.getStatus();

                if (failed && status < 400) {
                    status = 500;
                }

                String method =
                    sanitize(request.getMethod());

                String endpoint =
                    resolveEndpoint(request);

                if (status >= 500) {

                    logger.error(
                        "HTTP_REQUEST method={} endpoint={} status={} durationMs={}",
                        method,
                        endpoint,
                        status,
                        durationMs);

                } else if (status >= 400) {

                    logger.warn(
                        "HTTP_REQUEST method={} endpoint={} status={} durationMs={}",
                        method,
                        endpoint,
                        status,
                        durationMs);

                } else {

                    logger.info(
                        "HTTP_REQUEST method={} endpoint={} status={} durationMs={}",
                        method,
                        endpoint,
                        status,
                        durationMs);
                }

            } finally {

                if (previousRequestId == null) {

                    MDC.remove(MDC_REQUEST_ID);

                } else {

                    MDC.put(
                        MDC_REQUEST_ID,
                        previousRequestId);
                }
            }
        }
    }

    private String resolveEndpoint(
            HttpServletRequest request) {

        Object pattern = request.getAttribute(
            HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);

        if (pattern != null) {
            return sanitize(pattern.toString());
        }

        return "UNRESOLVED_ENDPOINT";
    }

    private String sanitize(String value) {

        if (value == null) {
            return "UNKNOWN";
        }

        String sanitized =
            value.replaceAll("[\\p{Cntrl}]", "_");

        return sanitized.length() > 200
            ? sanitized.substring(0, 200)
            : sanitized;
    }
}