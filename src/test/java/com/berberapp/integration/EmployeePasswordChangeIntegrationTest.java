package com.berberapp.integration;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import com.jayway.jsonpath.JsonPath;
import com.berberapp.entity.*;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.BarberShopRepository;
import org.springframework.transaction.support.TransactionTemplate;
import com.berberapp.enums.RefreshTokenRevocationReason;
import com.berberapp.repository.RefreshTokenRepository;
import com.berberapp.repository.UserRepository;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class EmployeePasswordChangeIntegrationTest extends BaseIntegrationTest {
    private static final String PASSWORD = "TestPassword123!";
    private static final String LOGOUT = "/api/auth/logout";
    
    private static final String CHANGE = "/api/employee/change-password";
    private static final String NEW = "NewPassword456!";
    @Autowired private org.springframework.security.crypto.password.PasswordEncoder encoder;
    @Autowired private MockMvc mvc;
    @Autowired private RefreshTokenRepository tokens;
    @Autowired private UserRepository users;
    @Autowired private EmployeeRepository employees;
    @Autowired private BarberShopRepository shops;
    @Autowired private TransactionTemplate transactions;

    @Test void shouldChangePassword() throws Exception {
        String e=register(); var p=login(e); change(p.access(),PASSWORD,NEW).andExpect(status().isNoContent()).andExpect(content().string(""));
        assertTrue(encoder.matches(NEW,users.findByEmail(e).orElseThrow().getPassword()));
        assertFalse(encoder.matches(PASSWORD,users.findByEmail(e).orElseThrow().getPassword()));
        assertFalse(users.findByEmail(e).orElseThrow().isPasswordChangeRequired());
    }
    @Test void shouldIncrementVersionOnce() throws Exception {
        String e=register(); var p=login(e); long v=version(e); change(p.access(),PASSWORD,NEW).andExpect(status().isNoContent());
        assertEquals(v+1,version(e)); change(p.access(),NEW,PASSWORD).andExpect(status().isUnauthorized()); assertEquals(v+1,version(e));
    }
    @Test void shouldRevokeAllFamiliesIncludingUsedTokens() throws Exception {
        String e=register(); var a=login(e); var b=login(e); var c=rotate(b.refresh()); change(a.access(),PASSWORD,NEW).andExpect(status().isNoContent());
        var rows=tokens.findAllByUser_IdOrderByIdAsc(users.findByEmail(e).orElseThrow().getId()); assertEquals(3,rows.size()); rows.forEach(t->assertRevoked(t,RefreshTokenRevocationReason.PASSWORD_CHANGED));
    }
    @Test void shouldRejectOldAccessTokens() throws Exception {
        String e=register(); var a=login(e); var b=login(e); change(a.access(),PASSWORD,NEW).andExpect(status().isNoContent()); notifications(a.access()).andExpect(status().isUnauthorized()); notifications(b.access()).andExpect(status().isUnauthorized());
    }
    @Test void shouldRejectOldRefreshTokens() throws Exception {
        String e=register(); var a=login(e); var b=login(e); change(a.access(),PASSWORD,NEW).andExpect(status().isNoContent()); rejectedRefresh(a.refresh()); rejectedRefresh(b.refresh());
    }
    @Test void shouldRejectOldPassword() throws Exception { String e=register(); var p=login(e); change(p.access(),PASSWORD,NEW).andExpect(status().isNoContent()); loginRequest(e,PASSWORD).andExpect(status().isUnauthorized()); }
    @Test void shouldAllowNewLoginAndRefresh() throws Exception { String e=register(); var p=login(e); change(p.access(),PASSWORD,NEW).andExpect(status().isNoContent()); var q=login(e,NEW); notifications(q.access()).andExpect(status().isOk()); assertEquals(version(e),token(q.refresh()).getTokenVersion()); rotate(q.refresh()); }
    @Test void shouldPreserveOtherUser() throws Exception { var a=login(register()); String e=register(); var b=login(e); long v=version(e); change(a.access(),PASSWORD,NEW).andExpect(status().isNoContent()); assertEquals(v,version(e)); notifications(b.access()).andExpect(status().isForbidden()); assertFalse(token(b.refresh()).isRevoked()); rotate(b.refresh()); }
    @Test void shouldPreservePreviousRevocation() throws Exception { String e=register(); var a=login(e); var b=login(e); logout(a.refresh()).andExpect(status().isOk()); var at=token(a.refresh()).getRevokedAt(); change(b.access(),PASSWORD,NEW).andExpect(status().isNoContent()); assertRevoked(a.refresh(),RefreshTokenRevocationReason.LOGOUT); assertEquals(at,token(a.refresh()).getRevokedAt()); assertRevoked(b.refresh(),RefreshTokenRevocationReason.PASSWORD_CHANGED); }
    @Test void shouldRejectWrongPasswordWithoutChanges() throws Exception { rejected("WrongPassword123!",NEW,"INVALID_CURRENT_PASSWORD"); }
    @Test void shouldRejectSamePasswordWithoutChanges() throws Exception { rejected(PASSWORD,PASSWORD,"PASSWORD_UNCHANGED"); }
    @Test void shouldRejectShortPassword() throws Exception { rejected(PASSWORD,"123","VALIDATION_ERROR"); }
    @Test void shouldRejectBlankPassword() throws Exception { rejected(PASSWORD,"","VALIDATION_ERROR"); }
    @Test void shouldRejectUnicodeByteOverflow() throws Exception { rejected(PASSWORD,"ü".repeat(37),"PASSWORD_TOO_LONG"); }
    @Test void shouldAccept72Bytes() throws Exception { String e=register(); var p=login(e); String password="A".repeat(72); change(p.access(),PASSWORD,password).andExpect(status().isNoContent()); login(e,password); }
    @Test void shouldRequireJwt() throws Exception { mvc.perform(patch(CHANGE).contentType(MediaType.APPLICATION_JSON).content(passwordBody(PASSWORD,NEW))).andExpect(status().isUnauthorized()); }
    @Test void shouldRejectInvalidJwt() throws Exception { change("invalid",PASSWORD,NEW).andExpect(status().isUnauthorized()); }
    @Test void shouldRejectMissingFields() throws Exception { var p=login(register()); mvc.perform(patch(CHANGE).header(HttpHeaders.AUTHORIZATION,"Bearer "+p.access()).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR")); }
    @Test void shouldRejectCustomer() throws Exception { checkRole("CUSTOMER"); }
    @Test void shouldRejectAdmin() throws Exception { checkRole("ADMIN"); }
    @Test void shouldRejectOwner() throws Exception { checkRole("BARBER_OWNER"); }
    @Test void shouldEnforceRequiredPasswordChange() throws Exception {
        var p=login(register());
        notifications(p.access()).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
        refresh(p.refresh()).andExpect(status().isOk()).andExpect(jsonPath("$.passwordChangeRequired").value(true));
        mvc.perform(patch("/api/auth/change-password").header(HttpHeaders.AUTHORIZATION,"Bearer "+p.access()).contentType(MediaType.APPLICATION_JSON).content(passwordBody(PASSWORD,NEW))).andExpect(status().isForbidden());
    }
    @Test void shouldRejectMismatch() throws Exception {
        String e=register(); var p=login(e); long v=version(e);
        mvc.perform(patch(CHANGE).header(HttpHeaders.AUTHORIZATION,"Bearer "+p.access()).contentType(MediaType.APPLICATION_JSON).content(passwordBody(PASSWORD,NEW).replace("\"confirmPassword\":\""+NEW,"\"confirmPassword\":\"Different123!"))).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("PASSWORDS_DO_NOT_MATCH"));
        assertEquals(v,version(e)); assertFalse(token(p.refresh()).isRevoked());
    }
    private void checkRole(String role) throws Exception { String e=transactions.execute(t->createUser(role,false).getEmail()); var p=login(e); change(p.access(),PASSWORD,NEW).andExpect(status().isForbidden()); }
    private void rejected(String old,String next,String code) throws Exception { String e=register(); var p=login(e); long v=version(e); String hash=users.findByEmail(e).orElseThrow().getPassword(); change(p.access(),old,next).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(code)); assertEquals(v,version(e)); assertEquals(hash,users.findByEmail(e).orElseThrow().getPassword()); assertFalse(token(p.refresh()).isRevoked()); notifications(p.access()).andExpect(status().isForbidden()); assertTrue(users.findByEmail(e).orElseThrow().isPasswordChangeRequired()); }
    private ResultActions change(String access,String old,String next) throws Exception { return mvc.perform(patch(CHANGE).header(HttpHeaders.AUTHORIZATION,"Bearer "+access).contentType(MediaType.APPLICATION_JSON).content(passwordBody(old,next))); }
    private String passwordBody(String old,String next) { return "{\"currentPassword\":\""+old+"\",\"newPassword\":\""+next+"\",\"confirmPassword\":\""+next+"\"}"; }
    private String register() {
        return transactions.execute(status -> {
            User owner=createUser("BARBER_OWNER",false);
            User account=createUser("EMPLOYEE",true);
            BarberShop shop=new BarberShop();
            shop.setName("Password Test Barber"); shop.setCity("Gumushane");
            shop.setDistrict("Kelkit"); shop.setAddress("Test Adres");
            shop.setPhone("05551234567"); shop.setOwner(owner);
            shops.saveAndFlush(shop);
            Employee employee=new Employee();
            employee.setName("Test Calisan"); employee.setPhone("05554443322");
            employee.setSpecialization("Sac Kesimi"); employee.setActive(true);
            employee.setBarberShop(shop); employee.setUser(account);
            employees.saveAndFlush(employee);
            return account.getEmail();
        });
    }
    private User createUser(String role, boolean required) {
        User user=new User(); user.setName("Password Test User");
        user.setEmail(UUID.randomUUID()+"@test.com"); user.setPassword(encoder.encode(PASSWORD));
        user.setPhone("05551234567"); user.setRole(role); user.setActive(true);
        user.setPasswordChangeRequired(required); return users.saveAndFlush(user);
    }
    private Pair login(String email) throws Exception {
        return login(email, PASSWORD);
    }
    private Pair login(String email, String password) throws Exception { return pair(loginRequest(email,password)); }
    private ResultActions loginRequest(String email,String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
            {"email":"%s","password":"%s"}
            """.formatted(email, password)));
    }
    private Pair rotate(String raw) throws Exception { return pair(refresh(raw)); }
    private Pair pair(ResultActions result) throws Exception {
        String json = result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String access = JsonPath.read(json, "$.token"); String refresh = JsonPath.read(json, "$.refreshToken");
        assertNotNull(access); assertNotNull(refresh); assertFalse(access.isBlank()); assertFalse(refresh.isBlank());
        return new Pair(access, refresh);
    }
    private ResultActions logout(String raw) throws Exception {
        return mvc.perform(post(LOGOUT).contentType(MediaType.APPLICATION_JSON).content(body(raw)));
    }
    private ResultActions refresh(String raw) throws Exception {
        return mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON).content(body(raw)));
    }
    private ResultActions notifications(String access) throws Exception {
        return mvc.perform(get("/api/notifications").header(HttpHeaders.AUTHORIZATION, "Bearer " + access));
    }
    private void rejectedRefresh(String raw) throws Exception {
        refresh(raw).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }
    private String body(String raw) { return "{\"refreshToken\":\"" + raw + "\"}"; }
    private long version(String email) { return users.findByEmail(email).orElseThrow().getTokenVersion(); }
    private String hash(String raw) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));
    }
    private RefreshToken token(String raw) throws Exception { return tokens.findByTokenHash(hash(raw)).orElseThrow(); }
    private void assertRevoked(String raw, RefreshTokenRevocationReason reason) throws Exception { assertRevoked(token(raw), reason); }
    private void assertRevoked(RefreshToken token, RefreshTokenRevocationReason reason) {
        assertTrue(token.isRevoked()); assertNotNull(token.getRevokedAt()); assertEquals(reason, token.getRevocationReason());
    }
    private record Pair(String access, String refresh) {}
}
