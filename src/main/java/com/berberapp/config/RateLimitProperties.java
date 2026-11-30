package com.berberapp.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

@Validated
@ConfigurationProperties("app.security.rate-limit")
public record RateLimitProperties(boolean enabled, @Min(1) @Max(1000000) int maxBuckets,
    @NotNull @Valid Limit general, @NotNull @Valid Limit login,
    @NotNull @Valid Limit register, @NotNull @Valid Limit refresh,
    @NotNull @Valid Limit logout, @NotNull @Valid Limit password,
    @NotNull @Valid Limit appointment) {
    public record Limit(@Min(1) @Max(1000000) long capacity, @NotNull Duration window) {
        @AssertTrue(message = "window must be between 1 second and 1 day")
        public boolean isWindowValid() {
            return window != null && window.compareTo(Duration.ofSeconds(1)) >= 0
                && window.compareTo(Duration.ofDays(1)) <= 0;
        }
    }
}
