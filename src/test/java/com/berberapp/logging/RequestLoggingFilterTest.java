package com.berberapp.logging;

import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.HandlerMapping;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.ServletException;

class RequestLoggingFilterTest {
    private final RequestLoggingFilter filter = new RequestLoggingFilter();
    private final Logger logger = (Logger) LoggerFactory.getLogger(RequestLoggingFilter.class);
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>() {
        @Override protected void append(ILoggingEvent event) {
            event.prepareForDeferredProcessing();
            super.append(event);
        }
    };
    private Level previousLevel;
    private String previousId;
    @BeforeEach void setup() {
        previousId = MDC.get("requestId");
        MDC.remove("requestId");
        previousLevel = logger.getLevel();
        logger.setLevel(Level.INFO);
        appender.start();
        logger.addAppender(appender);
    }
    @AfterEach void cleanup() {
        logger.detachAppender(appender);
        appender.stop();
        logger.setLevel(previousLevel);
        if (previousId == null) MDC.remove("requestId");
        else MDC.put("requestId", previousId);
    }
    private MockHttpServletResponse run(int status) throws Exception {
        var response = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest("GET", "/api/test"), response,
            (req,res) -> response.setStatus(status));
        return response;
    }
    private ILoggingEvent last() { return appender.list.get(appender.list.size()-1); }
    @Test void uniqueRequestIds() throws Exception {
        String a = run(200).getHeader("X-Request-ID");
        String b = run(200).getHeader("X-Request-ID");
        assertEquals(a, UUID.fromString(a).toString());
        assertNotEquals(a,b);
    }
    @Test void ignoresClientRequestIdAndSetsContext() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/test");
        request.addHeader("X-Request-ID", "untrusted");
        var response = new MockHttpServletResponse();
        filter.doFilter(request,response,(req,res) -> {
            String id = response.getHeader("X-Request-ID");
            assertNotNull(id);
            assertNotEquals("untrusted",id);
            assertEquals(id,req.getAttribute(RequestLoggingFilter.REQUEST_ID_ATTRIBUTE));
            assertEquals(id,MDC.get("requestId"));
        });
        assertEquals(response.getHeader("X-Request-ID"),last().getMDCPropertyMap().get("requestId"));
        assertNull(MDC.get("requestId"));
    }
    @Test void restoresPreviousContext() throws Exception {
        MDC.put("requestId","previous");
        run(200);
        assertEquals("previous",MDC.get("requestId"));
    }
    @Test void exceptionLogs500AndClearsContext() {
        var request = new MockHttpServletRequest("GET", "/api/test");
        var response = new MockHttpServletResponse();
        assertThrows(ServletException.class, () -> filter.doFilter(request,response,(req,res) -> {
            throw new ServletException("secret-exception");
        }));
        assertNull(MDC.get("requestId"));
        assertEquals(Level.ERROR,last().getLevel());
        assertTrue(last().getFormattedMessage().contains("status=500"));
        assertFalse(last().getFormattedMessage().contains("secret-exception"));
        assertNull(last().getThrowableProxy());
    }
    @Test void successLogsInfoAndDuration() throws Exception {
        run(201);
        assertEquals(Level.INFO,last().getLevel());
        assertTrue(last().getFormattedMessage().matches("HTTP_REQUEST method=GET endpoint=UNRESOLVED_ENDPOINT status=201 durationMs=\\d+"));
    }
    @Test void unauthorizedLogsWarning() throws Exception {
        run(401);
        assertEquals(Level.WARN,last().getLevel());
        assertTrue(last().getFormattedMessage().contains("status=401"));
    }
    @Test void forbiddenLogsWarning() throws Exception {
        run(403);
        assertEquals(Level.WARN,last().getLevel());
        assertTrue(last().getFormattedMessage().contains("status=403"));
    }
    @Test void rateLimitLogsWarning() throws Exception {
        run(429);
        assertEquals(Level.WARN,last().getLevel());
        assertTrue(last().getFormattedMessage().contains("status=429"));
    }
    @Test void serverErrorLogsError() throws Exception {
        run(503);
        assertEquals(Level.ERROR,last().getLevel());
        assertTrue(last().getFormattedMessage().contains("status=503"));
    }
    @Test void logsPatternWithoutSensitiveRequestData() throws Exception {
        var request = new MockHttpServletRequest("POST", "/api/users/private-path");
        request.setQueryString("email=private-email");
        request.addHeader("Authorization","Bearer private-token");
        request.setContent("{\"password\":\"private-password\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        filter.doFilter(request,new MockHttpServletResponse(),(req,res) ->
            req.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE,"/api/users/{id}"));
        String message = last().getFormattedMessage();
        assertTrue(message.contains("endpoint=/api/users/{id}"));
        assertFalse(message.contains("private-"));
    }
    @Test void sanitizesAndLimitsPattern() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/test");
        filter.doFilter(request,new MockHttpServletResponse(),(req,res) ->
            req.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE,"/a\n" + "x".repeat(250)));
        String message = last().getFormattedMessage();
        assertFalse(message.contains("\n"));
        assertTrue(message.contains("endpoint=/a_" + "x".repeat(197) + " status="));
    }
}
