package com.berberapp.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(
        prefix = "app.scheduling.appointment"
)
public class AppointmentAutomationProperties {

    @Min(1000)
    @Max(3600000)
    private long fixedDelay = 60000;

    @Min(0)
    @Max(3600000)
    private long initialDelay = 10000;

    @Min(1)
    @Max(60000)
    private int lockTimeout = 5000;

    @Min(1)
    @Max(1000)
    private int batchSize = 100;

    public long getFixedDelay() {
        return fixedDelay;
    }

    public void setFixedDelay(long fixedDelay) {
        this.fixedDelay = fixedDelay;
    }

    public long getInitialDelay() {
        return initialDelay;
    }

    public void setInitialDelay(long initialDelay) {
        this.initialDelay = initialDelay;
    }

    public int getLockTimeout() {
        return lockTimeout;
    }

    public void setLockTimeout(int lockTimeout) {
        this.lockTimeout = lockTimeout;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }
}