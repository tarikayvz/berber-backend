package com.berberapp.config;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.springframework.core.Ordered;
import com.berberapp.logging.RequestLoggingFilter;

class RequestLoggingConfigTest {
    @Test void registersEnabledFilterWithExpectedOrderAndMapping() {
        var registration = new RequestLoggingConfig().requestLoggingFilterRegistration(true);
        assertTrue(registration.isEnabled());
        assertInstanceOf(RequestLoggingFilter.class, registration.getFilter());
        assertEquals(Ordered.HIGHEST_PRECEDENCE + 10, registration.getOrder());
        assertEquals(java.util.Set.of("/*"), new java.util.HashSet<>(registration.getUrlPatterns()));
    }
    @Test void supportsDisablingFilter() {
        assertFalse(new RequestLoggingConfig().requestLoggingFilterRegistration(false).isEnabled());
    }
}
