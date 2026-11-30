package com.berberapp.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetails;

import com.berberapp.entity.User;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.ExpiredJwtException;

import jakarta.servlet.FilterChain;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    private static final String EMAIL =
            "test@example.com";

    private static final String TOKEN =
            "test-jwt-token";

    private static final String PASSWORD =
            "encoded-password";

    private static final String CHANGE_PASSWORD_PATH =
            "/api/employee/change-password";

    private static final String PROTECTED_PATH =
            "/api/employee/profile";

    @Mock
    private JwtService jwtService;

    @Mock
    private CustomUserDetailsService userDetailsService;

    @Mock
    private FilterChain filterChain;

    private ObjectMapper objectMapper;

    private SecurityErrorWriter securityErrorWriter;

    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private MockHttpServletRequest request;

    private MockHttpServletResponse response;

    private User user;

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        SecurityContextHolder.clearContext();

        objectMapper = new ObjectMapper();

        securityErrorWriter =
                new SecurityErrorWriter(objectMapper);

        jwtAuthenticationFilter =
                new JwtAuthenticationFilter(
                        jwtService,
                        userDetailsService,
                        securityErrorWriter);

        request = new MockHttpServletRequest();

        response = new MockHttpServletResponse();

        request.setMethod("GET");

        request.setRequestURI(PROTECTED_PATH);

        user = createUser("EMPLOYEE");
    }

    @AfterEach
    void tearDown() {

        SecurityContextHolder.clearContext();
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private User createUser(String role) {

        User testUser = new User();

        testUser.setName("Test User");

        testUser.setEmail(EMAIL);

        testUser.setPassword(PASSWORD);

        testUser.setPhone("05551234567");

        testUser.setRole(role);

        testUser.setActive(true);

        testUser.setPasswordChangeRequired(false);

        return testUser;
    }

    private void addBearerToken() {

        request.addHeader(
                "Authorization",
                "Bearer " + TOKEN);
    }

    private void mockValidToken() {

        addBearerToken();

        when(jwtService.extractEmail(TOKEN))
                .thenReturn(EMAIL);

        when(userDetailsService.loadActiveUser(EMAIL))
                .thenReturn(user);

        when(jwtService.isTokenValid(TOKEN, user))
                .thenReturn(true);
    }

    private void mockRequiredPasswordChange() {

        user.setRole("EMPLOYEE");

        user.setPasswordChangeRequired(true);

        mockValidToken();
    }

    private void executeFilter() throws Exception {

        jwtAuthenticationFilter.doFilter(
                request,
                response,
                filterChain);
    }

    private Authentication getAuthentication() {

        return SecurityContextHolder
                .getContext()
                .getAuthentication();
    }

    private void assertAuthenticated(String role) {

        Authentication authentication =
                getAuthentication();

        assertNotNull(authentication);

        assertTrue(
                authentication.isAuthenticated());

        assertEquals(
                EMAIL,
                authentication.getName());

        assertEquals(
                1,
                authentication.getAuthorities().size());

        assertTrue(
                authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                ("ROLE_" + role).equals(
                                        authority.getAuthority())));

        assertNull(authentication.getCredentials());
    }

    private void assertChainContinued()
            throws Exception {

        verify(filterChain, times(1))
                .doFilter(request, response);
    }

    private void assertUnauthenticated()
            throws Exception {

        assertNull(getAuthentication());

        assertChainContinued();
    }

    private void assertPasswordChangeRequired()
            throws Exception {

        assertNull(getAuthentication());

        assertEquals(
                HttpStatus.FORBIDDEN.value(),
                response.getStatus());

        assertNotNull(response.getContentType());

        assertTrue(
                response.getContentType()
                        .startsWith("application/json"));

        assertEquals(
                "UTF-8",
                response.getCharacterEncoding());

        JsonNode body = objectMapper.readTree(
                response.getContentAsString());

        assertEquals(
                403,
                body.get("status").asInt());

        assertEquals(
                "Forbidden",
                body.get("error").asText());

        assertEquals(
                "PASSWORD_CHANGE_REQUIRED",
                body.get("code").asText());

        assertEquals(
                "Devam etmeden once sifrenizi degistirmelisiniz",
                body.get("message").asText());

        assertEquals(
                request.getRequestURI(),
                body.get("path").asText());

        assertNotNull(body.get("timestamp"));

        assertFalse(body.get("timestamp").isNull());

        assertNotNull(body.get("validationErrors"));

        assertTrue(
                body.get("validationErrors").isObject());

        assertEquals(
                0,
                body.get("validationErrors").size());

        verifyNoInteractions(filterChain);
    }

    // ==========================================
    // AUTHORIZATION HEADER TESTS
    // ==========================================

    @Test
    void test01_shouldContinueWithoutAuthorizationHeader()
            throws Exception {

        executeFilter();

        assertUnauthenticated();

        verifyNoInteractions(
                jwtService,
                userDetailsService);
    }

    @Test
    void test02_shouldIgnoreBasicAuthorization()
            throws Exception {

        request.addHeader(
                "Authorization",
                "Basic dGVzdDp0ZXN0");

        executeFilter();

        assertUnauthenticated();

        verifyNoInteractions(
                jwtService,
                userDetailsService);
    }

    @Test
    void test03_shouldIgnoreInvalidBearerPrefix()
            throws Exception {

        request.addHeader(
                "Authorization",
                "bearer " + TOKEN);

        executeFilter();

        assertUnauthenticated();

        verifyNoInteractions(
                jwtService,
                userDetailsService);
    }

    @Test
    void test04_shouldRejectEmptyBearerToken()
            throws Exception {

        request.addHeader(
                "Authorization",
                "Bearer ");

        when(jwtService.extractEmail(""))
                .thenThrow(
                        new IllegalArgumentException(
                                "Empty token"));

        executeFilter();

        assertUnauthenticated();

        verifyNoInteractions(userDetailsService);
    }

    // ==========================================
    // SUCCESSFUL AUTHENTICATION TESTS
    // ==========================================

    @Test
    void test05_shouldAuthenticateCustomer()
            throws Exception {

        user.setRole("CUSTOMER");

        mockValidToken();

        executeFilter();

        assertAuthenticated("CUSTOMER");

        assertChainContinued();
    }

    @Test
    void test06_shouldAuthenticateAdmin()
            throws Exception {

        user.setRole("ADMIN");

        mockValidToken();

        executeFilter();

        assertAuthenticated("ADMIN");

        assertChainContinued();
    }

    @Test
    void test07_shouldAuthenticateBarberOwner()
            throws Exception {

        user.setRole("BARBER_OWNER");

        mockValidToken();

        executeFilter();

        assertAuthenticated("BARBER_OWNER");

        assertChainContinued();
    }

    @Test
    void test08_shouldAuthenticateEmployee()
            throws Exception {

        mockValidToken();

        executeFilter();

        assertAuthenticated("EMPLOYEE");

        assertChainContinued();
    }

    @Test
    void test09_shouldUseCurrentDatabaseRole()
            throws Exception {

        user.setRole("BARBER_OWNER");

        mockValidToken();

        executeFilter();

        assertAuthenticated("BARBER_OWNER");

        verify(jwtService, never())
                .extractRole(TOKEN);

        verify(userDetailsService, times(1))
                .loadActiveUser(EMAIL);

        assertChainContinued();
    }

    @Test
    void test10_shouldSetAuthenticationDetails()
            throws Exception {

        request.setRemoteAddr("127.0.0.1");

        mockValidToken();

        executeFilter();

        Authentication authentication =
                getAuthentication();

        assertNotNull(authentication);

        WebAuthenticationDetails details =
                assertInstanceOf(
                        WebAuthenticationDetails.class,
                        authentication.getDetails());

        assertEquals(
                "127.0.0.1",
                details.getRemoteAddress());

        assertChainContinued();
    }

    // ==========================================
    // INVALID TOKEN TESTS
    // ==========================================

    @Test
    void test11_shouldRejectInvalidJwt()
            throws Exception {

        addBearerToken();

        when(jwtService.extractEmail(TOKEN))
                .thenThrow(
                        new JwtException("Invalid JWT"));

        executeFilter();

        assertUnauthenticated();

        verifyNoInteractions(userDetailsService);
    }

    @Test
    void test12_shouldRejectExpiredJwt()
            throws Exception {

        addBearerToken();

        when(jwtService.extractEmail(TOKEN))
                .thenThrow(
                        new ExpiredJwtException(
                                null,
                                null,
                                "Expired JWT"));

        executeFilter();

        assertUnauthenticated();

        verifyNoInteractions(userDetailsService);
    }

    @Test
    void test13_shouldRejectIllegalArgument()
            throws Exception {

        addBearerToken();

        when(jwtService.extractEmail(TOKEN))
                .thenThrow(
                        new IllegalArgumentException(
                                "Invalid token"));

        executeFilter();

        assertUnauthenticated();

        verifyNoInteractions(userDetailsService);
    }

    @Test
    void test14_shouldRejectNullEmail()
            throws Exception {

        addBearerToken();

        when(jwtService.extractEmail(TOKEN))
                .thenReturn(null);

        executeFilter();

        assertUnauthenticated();

        verifyNoInteractions(userDetailsService);
    }

    @Test
    void test15_shouldRejectBlankEmail()
            throws Exception {

        addBearerToken();

        when(jwtService.extractEmail(TOKEN))
                .thenReturn("   ");

        executeFilter();

        assertUnauthenticated();

        verifyNoInteractions(userDetailsService);
    }

    @Test
    void test16_shouldRejectInvalidTokenVersion()
            throws Exception {

        addBearerToken();

        when(jwtService.extractEmail(TOKEN))
                .thenReturn(EMAIL);

        when(userDetailsService.loadActiveUser(EMAIL))
                .thenReturn(user);

        when(jwtService.isTokenValid(TOKEN, user))
                .thenReturn(false);

        executeFilter();

        assertUnauthenticated();

        verify(jwtService)
                .isTokenValid(TOKEN, user);
    }

    // ==========================================
    // USER ACCOUNT SECURITY TESTS
    // ==========================================

    @Test
    void test17_shouldRejectMissingUser()
            throws Exception {

        addBearerToken();

        when(jwtService.extractEmail(TOKEN))
                .thenReturn(EMAIL);

        when(userDetailsService.loadActiveUser(EMAIL))
                .thenThrow(
                        new UsernameNotFoundException(
                                "Kullanici bulunamadi"));

        executeFilter();

        assertUnauthenticated();

        verify(jwtService, never())
                .isTokenValid(TOKEN, user);
    }

    @Test
    void test18_shouldRejectInactiveUser()
            throws Exception {

        addBearerToken();

        when(jwtService.extractEmail(TOKEN))
                .thenReturn(EMAIL);

        when(userDetailsService.loadActiveUser(EMAIL))
                .thenThrow(
                        new UsernameNotFoundException(
                                "Kullanici hesabi aktif degil"));

        executeFilter();

        assertUnauthenticated();
    }

    @Test
    void test19_shouldRejectMissingEmployee()
            throws Exception {

        addBearerToken();

        when(jwtService.extractEmail(TOKEN))
                .thenReturn(EMAIL);

        when(userDetailsService.loadActiveUser(EMAIL))
                .thenThrow(
                        new UsernameNotFoundException(
                                "Calisan kaydi bulunamadi"));

        executeFilter();

        assertUnauthenticated();
    }

    @Test
    void test20_shouldRejectInactiveEmployee()
            throws Exception {

        addBearerToken();

        when(jwtService.extractEmail(TOKEN))
                .thenReturn(EMAIL);

        when(userDetailsService.loadActiveUser(EMAIL))
                .thenThrow(
                        new UsernameNotFoundException(
                                "Calisan aktif durumda degil"));

        executeFilter();

        assertUnauthenticated();
    }

    @Test
    void test21_shouldRejectInvalidUserRole()
            throws Exception {

        addBearerToken();

        when(jwtService.extractEmail(TOKEN))
                .thenReturn(EMAIL);

        when(userDetailsService.loadActiveUser(EMAIL))
                .thenThrow(
                        new UsernameNotFoundException(
                                "Kullanici rolu gecersiz"));

        executeFilter();

        assertUnauthenticated();
    }

    // ==========================================
    // EXISTING AUTHENTICATION TEST
    // ==========================================

    @Test
    void test22_shouldNotReplaceExistingAuthentication()
            throws Exception {

        Authentication existingAuthentication =
                new UsernamePasswordAuthenticationToken(
                        "existing-user",
                        null,
                        java.util.List.of());

        SecurityContextHolder.getContext()
                .setAuthentication(
                        existingAuthentication);

        addBearerToken();

        when(jwtService.extractEmail(TOKEN))
                .thenReturn(EMAIL);

        executeFilter();

        assertSame(
                existingAuthentication,
                getAuthentication());

        verifyNoInteractions(userDetailsService);

        assertChainContinued();
    }

    // ==========================================
    // REQUIRED PASSWORD CHANGE TESTS
    // ==========================================

    @Test
    void test23_shouldBlockEmployeeProfile()
            throws Exception {

        mockRequiredPasswordChange();

        request.setMethod("GET");

        request.setRequestURI(
                "/api/employee/profile");

        executeFilter();

        assertPasswordChangeRequired();
    }

    @Test
    void test24_shouldBlockEmployeeAppointments()
            throws Exception {

        mockRequiredPasswordChange();

        request.setMethod("GET");

        request.setRequestURI(
                "/api/employee/appointments");

        executeFilter();

        assertPasswordChangeRequired();
    }

    @Test
    void test25_shouldBlockNotifications()
            throws Exception {

        mockRequiredPasswordChange();

        request.setMethod("GET");

        request.setRequestURI(
                "/api/notifications");

        executeFilter();

        assertPasswordChangeRequired();
    }

    @Test
    void test26_shouldBlockNotificationReadOperation()
            throws Exception {

        mockRequiredPasswordChange();

        request.setMethod("PATCH");

        request.setRequestURI(
                "/api/notifications/1/read");

        executeFilter();

        assertPasswordChangeRequired();
    }

    @Test
    void test27_shouldAllowPasswordChange()
            throws Exception {

        mockRequiredPasswordChange();

        request.setMethod("PATCH");

        request.setRequestURI(
                CHANGE_PASSWORD_PATH);

        executeFilter();

        assertAuthenticated("EMPLOYEE");

        assertChainContinued();
    }

    @Test
    void test28_shouldRejectWrongPasswordChangeMethod()
            throws Exception {

        mockRequiredPasswordChange();

        request.setMethod("POST");

        request.setRequestURI(
                CHANGE_PASSWORD_PATH);

        executeFilter();

        assertPasswordChangeRequired();
    }

    @Test
    void test29_shouldRejectSimilarPasswordChangePath()
            throws Exception {

        mockRequiredPasswordChange();

        request.setMethod("PATCH");

        request.setRequestURI(
                CHANGE_PASSWORD_PATH + "/extra");

        executeFilter();

        assertPasswordChangeRequired();
    }

    @Test
    void test30_shouldAllowPasswordChangeWithContextPath()
            throws Exception {

        mockRequiredPasswordChange();

        request.setContextPath("/berber");

        request.setMethod("PATCH");

        request.setRequestURI(
                "/berber" + CHANGE_PASSWORD_PATH);

        executeFilter();

        assertAuthenticated("EMPLOYEE");

        assertChainContinued();
    }

    // ==========================================
    // PUBLIC ENDPOINT TESTS
    // ==========================================

    @Test
    void test31_shouldAllowPublicLoginEndpoint()
            throws Exception {

        mockRequiredPasswordChange();

        request.setMethod("POST");

        request.setRequestURI(
                "/api/auth/login");

        executeFilter();

        assertAuthenticated("EMPLOYEE");

        assertChainContinued();
    }

    @Test
    void test32_shouldAllowPublicRegisterEndpoint()
            throws Exception {

        mockRequiredPasswordChange();

        request.setMethod("POST");

        request.setRequestURI(
                "/api/auth/register");

        executeFilter();

        assertAuthenticated("EMPLOYEE");

        assertChainContinued();
    }

    @Test
    void test33_shouldAllowPublicBarberShopsEndpoint()
            throws Exception {

        mockRequiredPasswordChange();

        request.setMethod("GET");

        request.setRequestURI(
                "/api/barbershops");

        executeFilter();

        assertAuthenticated("EMPLOYEE");

        assertChainContinued();
    }

    @Test
    void test34_shouldAllowPublicHelloEndpoint()
            throws Exception {

        mockRequiredPasswordChange();

        request.setMethod("GET");

        request.setRequestURI(
                "/api/hello");

        executeFilter();

        assertAuthenticated("EMPLOYEE");

        assertChainContinued();
    }

    // ==========================================
    // NON EMPLOYEE PASSWORD CHANGE TEST
    // ==========================================

    @Test
    void test35_shouldNotApplyEmployeeRestrictionToCustomer()
            throws Exception {

        user.setRole("CUSTOMER");

        user.setPasswordChangeRequired(true);

        mockValidToken();

        request.setMethod("GET");

        request.setRequestURI(
                "/api/customer/appointments");

        executeFilter();

        assertAuthenticated("CUSTOMER");

        assertChainContinued();
    }
}