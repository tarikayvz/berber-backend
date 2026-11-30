package com.berberapp.security;

import java.io.IOException;

import org.springframework.http.HttpStatus;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.berberapp.entity.User;

import io.jsonwebtoken.JwtException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter
        extends OncePerRequestFilter {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String BEARER_PREFIX =
        "Bearer ";

    private static final String EMPLOYEE_ROLE =
        "EMPLOYEE";

    private static final String CHANGE_PASSWORD_PATH =
        "/api/employee/change-password";

    private static final String REFRESH_TOKEN_PATH =
        "/api/auth/refresh";

    private static final String LOGOUT_PATH =
        "/api/auth/logout";

    private static final String LOGOUT_ALL_PATH =
        "/api/auth/logout-all";

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final JwtService jwtService;

    private final CustomUserDetailsService
        userDetailsService;

    private final SecurityErrorWriter
        securityErrorWriter;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public JwtAuthenticationFilter(

            JwtService jwtService,

            CustomUserDetailsService
                userDetailsService,

            SecurityErrorWriter
                securityErrorWriter) {

        this.jwtService =
            jwtService;

        this.userDetailsService =
            userDetailsService;

        this.securityErrorWriter =
            securityErrorWriter;
    }

    // ==========================================
    // JWT FILTER EXCLUSION
    // ==========================================

    @Override
    protected boolean shouldNotFilter(
            HttpServletRequest request) {

        // Refresh ve logout endpointleri access token kullanmaz.
        //
        // Authorization header gonderilse bile
        // JWT dogrulama islemi yapilmaz.
        //
        // Kimlik ve oturum guvenligi kontrolleri
        // RefreshTokenService tarafinda uygulanir.

        return isRefreshTokenRequest(request)
            || isLogoutRequest(request);
    }

    // ==========================================
    // JWT AUTHENTICATION FILTER
    // ==========================================

    @Override
    protected void doFilterInternal(

            HttpServletRequest request,

            HttpServletResponse response,

            FilterChain filterChain)

            throws ServletException, IOException {

        String authHeader =
            request.getHeader("Authorization");

        // Bearer token bulunmuyorsa
        // istegi sonraki filtreye aktar.

        if (authHeader == null
                || !authHeader.startsWith(
                    BEARER_PREFIX)) {

            filterChain.doFilter(
                request,
                response);

            return;
        }

        String token =
            authHeader.substring(
                BEARER_PREFIX.length());

        try {

            // JWT imzasi ve suresi kontrol edilir.

            String email =
                jwtService.extractEmail(token);

            if (email != null
                    && !email.isBlank()
                    && SecurityContextHolder
                        .getContext()
                        .getAuthentication() == null) {

                // Kullanici ve calisan aktifligi
                // veritabanindan kontrol edilir.

                User user =
                    userDetailsService
                        .loadActiveUser(email);

                // JWT tokenVersion kontrolu.

                if (jwtService.isTokenValid(
                        token,
                        user)) {

                    // Zorunlu sifre degisikligi
                    // kontrolu.

                    if (isPasswordChangeRequired(user)

                            && !isChangePasswordRequest(
                                request)

                            && !isPublicRequest(
                                request)

                            && !isLogoutAllRequest(
                                request)) {

                        SecurityContextHolder
                            .clearContext();

                        writePasswordChangeRequiredResponse(
                            request,
                            response);

                        return;
                    }

                    // Dogrulanmis JWT icerisindeki
                    // tokenVersion bilgisi alinir.

                    long authenticatedTokenVersion =
                        jwtService.extractTokenVersion(
                            token);

                    // JWT surumu ile kullanici
                    // snapshot surumu tekrar karsilastirilir.

                    if (authenticatedTokenVersion
                            != user.getTokenVersion()) {

                        SecurityContextHolder
                            .clearContext();

                    } else {

                        authenticateUser(
                            user,
                            authenticatedTokenVersion,
                            request);
                    }

                } else {

                    SecurityContextHolder
                        .clearContext();
                }
            }

        } catch (JwtException

                | IllegalArgumentException

                | UsernameNotFoundException exception) {

            // Gecersiz JWT veya kullanici durumunda
            // authentication temizlenir.

            SecurityContextHolder
                .clearContext();
        }

        filterChain.doFilter(
            request,
            response);
    }

    // ==========================================
    // KULLANICIYI AUTHENTICATE ET
    // ==========================================

    private void authenticateUser(

            User user,

            long authenticatedTokenVersion,

            HttpServletRequest request) {

        // Rol bilgisi veritabanindaki
        // guncel kullanicidan alinir.
        //
        // TokenVersion bilgisi dogrulanmis
        // JWT icerisinden alinir.

        AuthenticatedUserPrincipal principal =
            new AuthenticatedUserPrincipal(

                user.getId(),

                user.getEmail(),

                user.getRole(),

                authenticatedTokenVersion
            );

        UsernamePasswordAuthenticationToken authToken =
            new UsernamePasswordAuthenticationToken(

                principal,

                null,

                principal.getAuthorities()
            );

        authToken.setDetails(

            new WebAuthenticationDetailsSource()

                .buildDetails(request)
        );

        SecurityContext securityContext =
            SecurityContextHolder
                .createEmptyContext();

        securityContext.setAuthentication(
            authToken);

        SecurityContextHolder.setContext(
            securityContext);
    }

    // ==========================================
    // ZORUNLU SIFRE DEGISIKLIGI KONTROLU
    // ==========================================

    private boolean isPasswordChangeRequired(
            User user) {

        return EMPLOYEE_ROLE.equals(
                    user.getRole())

                && user.isPasswordChangeRequired();
    }

    // ==========================================
    // SIFRE DEGISTIRME ISTEGI KONTROLU
    // ==========================================

    private boolean isChangePasswordRequest(
            HttpServletRequest request) {

        return "PATCH".equals(
                    request.getMethod())

                && CHANGE_PASSWORD_PATH.equals(
                    getRequestPath(request));
    }

    // ==========================================
    // REFRESH TOKEN ISTEGI KONTROLU
    // ==========================================

    private boolean isRefreshTokenRequest(
            HttpServletRequest request) {

        return "POST".equals(
                    request.getMethod())

                && REFRESH_TOKEN_PATH.equals(
                    getRequestPath(request));
    }

    // ==========================================
    // LOGOUT ISTEKLERI
    // ==========================================

    private boolean isLogoutRequest(HttpServletRequest request) {
        return "POST".equals(request.getMethod())
            && LOGOUT_PATH.equals(getRequestPath(request));
    }

    private boolean isLogoutAllRequest(HttpServletRequest request) {
        return "POST".equals(request.getMethod())
            && LOGOUT_ALL_PATH.equals(getRequestPath(request));
    }

    // ==========================================
    // HERKESE ACIK ENDPOINT KONTROLU
    // ==========================================

    private boolean isPublicRequest(
            HttpServletRequest request) {

        String path =
            getRequestPath(request);

        String method =
            request.getMethod();

        if ("POST".equals(method)) {

            return "/api/auth/login".equals(path)

                || "/api/auth/register".equals(path)

                || REFRESH_TOKEN_PATH.equals(path)
                || LOGOUT_PATH.equals(path);
        }

        if ("GET".equals(method)) {

            return "/api/barbershops".equals(path)

                || "/api/hello".equals(path);
        }

        return false;
    }

    // ==========================================
    // REQUEST PATH GETIR
    // ==========================================

    private String getRequestPath(
            HttpServletRequest request) {

        return request.getRequestURI()

            .substring(
                request.getContextPath().length());
    }

    // ==========================================
    // ZORUNLU SIFRE DEGISIKLIGI HATA YANITI
    // ==========================================

    private void writePasswordChangeRequiredResponse(

            HttpServletRequest request,

            HttpServletResponse response)

            throws IOException {

        securityErrorWriter.write(

            request,

            response,

            HttpStatus.FORBIDDEN,

            "PASSWORD_CHANGE_REQUIRED",

            "Devam etmeden once sifrenizi degistirmelisiniz"
        );
    }
}
