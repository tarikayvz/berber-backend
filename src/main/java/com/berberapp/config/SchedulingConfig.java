package com.berberapp.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import org.springframework.context.annotation.Configuration;

import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableConfigurationProperties({
    AppointmentAutomationProperties.class,
    AppointmentReminderProperties.class
})
public class SchedulingConfig {

    @Configuration
    @EnableScheduling
    @ConditionalOnProperty(
        name = "app.scheduling.enabled",
        havingValue = "true",
        matchIfMissing = false
    )
    public static class SchedulingEnabledConfig {

    }
}