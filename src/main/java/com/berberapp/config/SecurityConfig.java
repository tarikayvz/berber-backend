package com.berberapp.config;

import jakarta.servlet.DispatcherType;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.boot.web.servlet.FilterRegistrationBean;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.berberapp.security.JwtAuthenticationFilter;
import com.berberapp.security.IpRateLimitFilter;
import com.berberapp.security.UserRateLimitFilter;
import com.berberapp.security.SecurityErrorWriter;
import com.berberapp.service.RateLimitService;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.berberapp.security.CustomAuthenticationEntryPoint;
import com.berberapp.security.CustomAccessDeniedHandler;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(RateLimitProperties.class)
public class SecurityConfig {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String[] SWAGGER_ENDPOINTS = {
        "/swagger-ui.html",
        "/swagger-ui/**",
        "/v3/api-docs",
        "/v3/api-docs/**",
        "/v3/api-docs.yaml"
    };

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final JwtAuthenticationFilter
        jwtAuthenticationFilter;

    private final CustomAuthenticationEntryPoint
        authenticationEntryPoint;

    private final CustomAccessDeniedHandler
        accessDeniedHandler;

    private final boolean swaggerEnabled;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            CustomAuthenticationEntryPoint authenticationEntryPoint,
            CustomAccessDeniedHandler accessDeniedHandler,
            @Value("${app.swagger.enabled:false}")
            boolean swaggerEnabled) {

        this.jwtAuthenticationFilter =
            jwtAuthenticationFilter;

        this.authenticationEntryPoint =
            authenticationEntryPoint;

        this.accessDeniedHandler =
            accessDeniedHandler;

        this.swaggerEnabled =
            swaggerEnabled;
    }

    // ==========================================
    // SECURITY FILTER CHAIN
    // ==========================================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http, RateLimitProperties rateLimitProperties,
            RateLimitService rateLimitService, SecurityErrorWriter securityErrorWriter)
            throws Exception {

        http

            // ==========================================
            // REST API GUVENLIK AYARLARI
            // ==========================================

            .csrf(AbstractHttpConfigurer::disable)

            .formLogin(AbstractHttpConfigurer::disable)

            .httpBasic(AbstractHttpConfigurer::disable)

            // ==========================================
            // JWT - STATELESS SESSION
            // ==========================================

            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS))

            // ==========================================
            // ENDPOINT YETKILENDIRMELERI
            // ==========================================

            .authorizeHttpRequests(auth -> {

                // ERROR DISPATCHER

                auth.dispatcherTypeMatchers(
                    DispatcherType.ERROR)
                    .permitAll();

                // ==========================================
                // SWAGGER / OPENAPI ENDPOINTS
                // ==========================================

                if (swaggerEnabled) {

                    auth.requestMatchers(
                        HttpMethod.GET,
                        SWAGGER_ENDPOINTS)
                        .permitAll();

                } else {

                    auth.requestMatchers(
                        SWAGGER_ENDPOINTS)
                        .denyAll();
                }

                // ==========================================
                // PUBLIC AUTH ENDPOINTS
                // ==========================================

                auth.requestMatchers(
                    HttpMethod.POST,
                    "/api/auth/register",
                    "/api/auth/login",
                    "/api/auth/refresh",
                    "/api/auth/logout")
                    .permitAll();

                auth.requestMatchers(
                    HttpMethod.POST,
                    "/api/auth/logout-all")
                    .authenticated();

                // General password change (employees use their own endpoint).
                auth.requestMatchers(
                    HttpMethod.PATCH,
                    "/api/auth/change-password")
                    .hasAnyRole("CUSTOMER", "BARBER_OWNER", "ADMIN");

                // ==========================================
                // PUBLIC GET ENDPOINTS
                // ==========================================

                auth.requestMatchers(
                    HttpMethod.GET,
                    "/api/barbershops",
                    "/api/hello")
                    .permitAll();

                // ==========================================
                // ADMIN ENDPOINTS
                // ==========================================

                auth.requestMatchers(
                    "/api/admin/**")
                    .hasRole("ADMIN");

                // ==========================================
                // BARBER OWNER ENDPOINTS
                // ==========================================

                auth.requestMatchers(
                    "/api/owner/**")
                    .hasRole("BARBER_OWNER");

                // ==========================================
                // CUSTOMER ENDPOINTS
                // ==========================================

                auth.requestMatchers(
                    "/api/customer/**")
                    .hasRole("CUSTOMER");

                // ==========================================
                // EMPLOYEE ENDPOINTS
                // ==========================================

                auth.requestMatchers(
                    HttpMethod.PATCH,
                    "/api/employee/change-password")
                    .hasRole("EMPLOYEE");

                auth.requestMatchers(
                    "/api/employee/**")
                    .hasRole("EMPLOYEE");

                // ==========================================
                // NOTIFICATION ENDPOINTS
                // ==========================================

                auth.requestMatchers(
                    HttpMethod.GET,
                    "/api/notifications",
                    "/api/notifications/**")
                    .authenticated();

                auth.requestMatchers(
                    HttpMethod.PATCH,
                    "/api/notifications/**")
                    .authenticated();

                auth.requestMatchers(
                    HttpMethod.DELETE,
                    "/api/notifications/**")
                    .authenticated();

                // ==========================================
                // DENY ALL OTHER REQUESTS
                // ==========================================

                auth.anyRequest()
                    .denyAll();
            })

            // ==========================================
            // GLOBAL SECURITY ERROR HANDLING
            // ==========================================

            .exceptionHandling(exception -> exception

                .authenticationEntryPoint(
                    authenticationEntryPoint)

                .accessDeniedHandler(
                    accessDeniedHandler)
            )

            // ==========================================
            // JWT FILTER
            // ==========================================

            .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(new IpRateLimitFilter(rateLimitProperties, rateLimitService,
                securityErrorWriter), JwtAuthenticationFilter.class)
            .addFilterAfter(new UserRateLimitFilter(rateLimitProperties, rateLimitService,
                securityErrorWriter), JwtAuthenticationFilter.class);

        return http.build();
    }

    // ==========================================
    // JWT FILTRESININ IKI DEFA CALISMASINI ENGELLE
    // ==========================================

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter>
            jwtFilterRegistration() {

        FilterRegistrationBean<JwtAuthenticationFilter>
            registration = new FilterRegistrationBean<>();

        registration.setFilter(
            jwtAuthenticationFilter);

        registration.setEnabled(false);

        return registration;
    }
}
