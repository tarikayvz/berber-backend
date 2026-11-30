package com.berberapp.config;

import jakarta.servlet.DispatcherType;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

import com.berberapp.logging.RequestLoggingFilter;

@Configuration
public class RequestLoggingConfig {

    @Bean
    public FilterRegistrationBean<RequestLoggingFilter>
            requestLoggingFilterRegistration(

                @Value("${app.logging.request.enabled:true}")
                boolean enabled) {

        FilterRegistrationBean<RequestLoggingFilter>
            registration = new FilterRegistrationBean<>();

        registration.setFilter(
            new RequestLoggingFilter());

        registration.setName(
            "requestLoggingFilter");

        registration.addUrlPatterns("/*");

        registration.setDispatcherTypes(
            DispatcherType.REQUEST);

        registration.setOrder(
            Ordered.HIGHEST_PRECEDENCE + 10);

        registration.setEnabled(enabled);

        return registration;
    }
}