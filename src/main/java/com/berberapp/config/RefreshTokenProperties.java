package com.berberapp.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Component
@Validated
@ConfigurationProperties(prefix = "app.security.refresh-token")
public class RefreshTokenProperties {

    // ==========================================
    // CONFIGURATION FIELDS
    // ==========================================

    @NotNull
    private Duration expiration = Duration.ofDays(30);

    @Min(32)
    @Max(128)
    private int tokenBytes = 32;

    @NotNull
    private Duration retention = Duration.ofDays(7);

    // ==========================================
    // VALIDATION
    // ==========================================

    @AssertTrue(
        message = "Refresh token expiration must be positive"
    )
    public boolean isExpirationValid() {

        return expiration != null
            && !expiration.isZero()
            && !expiration.isNegative();
    }

    @AssertTrue(
        message = "Refresh token retention cannot be negative"
    )
    public boolean isRetentionValid() {

        return retention != null
            && !retention.isNegative();
    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public Duration getExpiration() {

        return expiration;
    }

    public void setExpiration(Duration expiration) {

        this.expiration = expiration;
    }

    public int getTokenBytes() {

        return tokenBytes;
    }

    public void setTokenBytes(int tokenBytes) {

        this.tokenBytes = tokenBytes;
    }

    public Duration getRetention() {

        return retention;
    }

    public void setRetention(Duration retention) {

        this.retention = retention;
    }
}