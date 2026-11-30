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
class EmployeePasswordResetIntegrationTest extends BaseIntegrationTest {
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

    @Test void shouldResetPassword() throws Exception {
        var f=fixture(); var o=login(f.owner());
        reset(f,o.access(),NEW).andExpect(status().isOk())
            .andExpect(jsonPath("$.passwordChangeRequired").value(true))
            .andExpect(jsonPath("$.password").doesNotExist())
            .andExpect(jsonPath("$.temporaryPassword").doesNotExist())
            .andExpect(jsonPath("$.token").doesNotExist())
            .andExpect(jsonPath("$.refreshToken").doesNotExist());
        assertTrue(encoder.matches(NEW,account(f).getPassword()));
        assertTrue(account(f).isPasswordChangeRequired());
        assertTrue(account(f).isActive());
    }
    @Test void shouldIncrementVersionOnce() throws Exception {
        var f=fixture(); long v=version(f.email()); reset(f,login(f.owner()).access(),NEW).andExpect(status().isOk()); assertEquals(v+1,version(f.email()));
    }
    @Test void shouldRevokeAllFamilies() throws Exception {
        var f=fixture(); var a=login(f.email()); var b=login(f.email()); var c=rotate(b.refresh());
        reset(f,login(f.owner()).access(),NEW).andExpect(status().isOk());
        var rows=tokens.findAllByUser_IdOrderByIdAsc(account(f).getId()); assertEquals(3,rows.size());
        rows.forEach(t->assertRevoked(t,RefreshTokenRevocationReason.PASSWORD_CHANGED));
        for(var p:java.util.List.of(a,b,c)){ notifications(p.access()).andExpect(status().isUnauthorized()); rejectedRefresh(p.refresh()); }
    }
    @Test void shouldRejectOldPassword() throws Exception { var f=fixture(); reset(f,login(f.owner()).access(),NEW).andExpect(status().isOk()); loginRequest(f.email(),PASSWORD).andExpect(status().isUnauthorized()); }
    @Test void shouldRequirePasswordChangeAfterReset() throws Exception {
        var f=fixture(); reset(f,login(f.owner()).access(),NEW).andExpect(status().isOk());
        var p=pair(loginRequest(f.email(),NEW).andExpect(jsonPath("$.passwordChangeRequired").value(true)));
        notifications(p.access()).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
        refresh(p.refresh()).andExpect(status().isOk()).andExpect(jsonPath("$.passwordChangeRequired").value(true));
    }
    @Test void shouldPreserveOwnerSessions() throws Exception {
        var f=fixture(); var o=login(f.owner()); long v=version(f.owner()); reset(f,o.access(),NEW).andExpect(status().isOk());
        assertEquals(v,version(f.owner())); notifications(o.access()).andExpect(status().isOk()); assertFalse(token(o.refresh()).isRevoked()); rotate(o.refresh());
    }
    @Test void shouldPreserveOtherEmployee() throws Exception {
        var f=fixture(); var b=fixture(); var p=login(b.email()); long v=version(b.email()); String h=account(b).getPassword();
        reset(f,login(f.owner()).access(),NEW).andExpect(status().isOk()); assertEquals(v,version(b.email())); assertEquals(h,account(b).getPassword()); notifications(p.access()).andExpect(status().isOk()); assertFalse(token(p.refresh()).isRevoked()); rotate(p.refresh());
    }
    @Test void shouldPreservePreviousRevocation() throws Exception {
        var f=fixture(); var a=login(f.email()); var b=login(f.email()); logout(a.refresh()).andExpect(status().isOk()); var at=token(a.refresh()).getRevokedAt();
        reset(f,login(f.owner()).access(),NEW).andExpect(status().isOk()); assertRevoked(a.refresh(),RefreshTokenRevocationReason.LOGOUT); assertEquals(at,token(a.refresh()).getRevokedAt()); assertRevoked(b.refresh(),RefreshTokenRevocationReason.PASSWORD_CHANGED);
    }
    @Test void shouldRejectForeignOwner() throws Exception { var f=fixture(); var b=fixture(); rejected(f,login(b.owner()).access(),NEW,404,"EMPLOYEE_NOT_FOUND"); }
    @Test void shouldRejectSamePassword() throws Exception { var f=fixture(); rejected(f,login(f.owner()).access(),PASSWORD,400,"PASSWORD_UNCHANGED"); }
    @Test void shouldRejectShortPassword() throws Exception { var f=fixture(); rejected(f,login(f.owner()).access(),"123",400,"VALIDATION_ERROR"); }
    @Test void shouldRejectBlankPassword() throws Exception { var f=fixture(); rejected(f,login(f.owner()).access(),"",400,"VALIDATION_ERROR"); }
    @Test void shouldRejectUnicodeOverflow() throws Exception { var f=fixture(); rejected(f,login(f.owner()).access(),"ü".repeat(37),400,"PASSWORD_TOO_LONG"); }
    @Test void shouldAccept72Bytes() throws Exception { var f=fixture(); String p="A".repeat(72); reset(f,login(f.owner()).access(),p).andExpect(status().isOk()); login(f.email(),p); }
    @Test void shouldRequireJwt() throws Exception { var f=fixture(); mvc.perform(patch(path(f)).contentType(MediaType.APPLICATION_JSON).content(resetBody(NEW))).andExpect(status().isUnauthorized()); }
    @Test void shouldRejectInvalidJwt() throws Exception { var f=fixture(); reset(f,"invalid",NEW).andExpect(status().isUnauthorized()); }
    @Test void shouldRejectCustomer() throws Exception { checkRole("CUSTOMER"); }
    @Test void shouldRejectAdmin() throws Exception { checkRole("ADMIN"); }
    @Test void shouldRejectEmployee() throws Exception { var f=fixture(); rejected(f,login(f.email()).access(),NEW,403,null); }
    @Test void shouldRejectMissingField() throws Exception { var f=fixture(); mvc.perform(patch(path(f)).header(HttpHeaders.AUTHORIZATION,"Bearer "+login(f.owner()).access()).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR")); }
    @Test void shouldCompleteResetAndChangeLifecycle() throws Exception {
        var f=fixture(); long v=version(f.email()); reset(f,login(f.owner()).access(),NEW).andExpect(status().isOk()); var p=login(f.email(),NEW); var q=rotate(p.refresh()); String next="FinalPassword789!";
        mvc.perform(patch(CHANGE).header(HttpHeaders.AUTHORIZATION,"Bearer "+q.access()).contentType(MediaType.APPLICATION_JSON).content("{\"currentPassword\":\""+NEW+"\",\"newPassword\":\""+next+"\",\"confirmPassword\":\""+next+"\"}")).andExpect(status().isNoContent());
        assertEquals(v+2,version(f.email())); assertFalse(account(f).isPasswordChangeRequired());
        for(var t:java.util.List.of(p,q)){ assertRevoked(t.refresh(),RefreshTokenRevocationReason.PASSWORD_CHANGED); rejectedRefresh(t.refresh()); notifications(t.access()).andExpect(status().isUnauthorized()); }
        loginRequest(f.email(),NEW).andExpect(status().isUnauthorized()); var fresh=login(f.email(),next); notifications(fresh.access()).andExpect(status().isOk()); rotate(fresh.refresh());
    }
    private void checkRole(String role) throws Exception { var f=fixture(); String email=transactions.execute(t->createUser(role,false).getEmail()); rejected(f,login(email).access(),NEW,403,null); }
    private void rejected(Fixture f,String access,String password,int http,String code) throws Exception {
        var p=login(f.email()); long v=version(f.email()); String h=account(f).getPassword();
        var result=reset(f,access,password).andExpect(status().is(http)); if(code!=null) result.andExpect(jsonPath("$.code").value(code));
        assertEquals(v,version(f.email())); assertEquals(h,account(f).getPassword()); assertFalse(account(f).isPasswordChangeRequired()); assertFalse(token(p.refresh()).isRevoked()); notifications(p.access()).andExpect(status().isOk());
    }
    private String path(Fixture f){ return "/api/owner/employees/"+f.id()+"/account/reset-password"; }
    private String resetBody(String p){ return "{\"temporaryPassword\":\""+p+"\"}"; }
    private ResultActions reset(Fixture f,String access,String password) throws Exception { return mvc.perform(patch(path(f)).header(HttpHeaders.AUTHORIZATION,"Bearer "+access).contentType(MediaType.APPLICATION_JSON).content(resetBody(password))); }
    private User account(Fixture f){ return users.findByEmail(f.email()).orElseThrow(); }
    private record Fixture(Long id,String owner,String email) {}
    private Fixture fixture() {
        return transactions.execute(status -> {
            User owner=createUser("BARBER_OWNER",false);
            User account=createUser("EMPLOYEE",false);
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
            return new Fixture(employee.getId(),owner.getEmail(),account.getEmail());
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
