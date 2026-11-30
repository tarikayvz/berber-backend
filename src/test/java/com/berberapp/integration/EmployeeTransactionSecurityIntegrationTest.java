package com.berberapp.integration;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
class EmployeeTransactionSecurityIntegrationTest extends BaseIntegrationTest {
    private static final String PASSWORD = "TestPassword123!";
    private static final String LOGOUT = "/api/auth/logout";
    
    @Autowired private org.springframework.security.crypto.password.PasswordEncoder encoder;
    @Autowired private MockMvc mvc;
    @Autowired private RefreshTokenRepository tokens;
    @Autowired private UserRepository users;
    @Autowired private EmployeeRepository employees;
    @Autowired private BarberShopRepository shops;
    @Autowired private TransactionTemplate transactions;

    @Autowired private com.berberapp.service.EmployeeService employeeService;
    @Autowired private com.berberapp.service.EmployeeAccountService accountService;

    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldRejectStaleOwnerPrincipal(boolean accountOnly) throws Exception {
        var f=fixture(); var p=login(f.email()); legacyDisable(f,accountOnly);
        var owner=users.findByEmail(f.owner()).orElseThrow();
        long oldVersion=owner.getTokenVersion(); long targetVersion=version(f.email());
        transactions.executeWithoutResult(t->{ var u=users.findById(owner.getId()).orElseThrow();
            u.incrementTokenVersion(); users.saveAndFlush(u); });
        var principal=new com.berberapp.security.AuthenticatedUserPrincipal(owner.getId(),f.owner(),"BARBER_OWNER",oldVersion);
        var context=org.springframework.security.core.context.SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(principal,null,principal.getAuthorities()));
        org.springframework.security.core.context.SecurityContextHolder.setContext(context);
        try {
            assertThrows(com.berberapp.exception.UnauthorizedException.class,()->{
                if(accountOnly) accountService.activateAccount(f.id(),f.owner());
                else employeeService.activateEmployee(f.id(),f.owner());
            });
        } finally { org.springframework.security.core.context.SecurityContextHolder.clearContext(); }
        assertEquals(targetVersion,version(f.email()));
        assertEquals(accountOnly,profileActive(f)); assertEquals(!accountOnly,account(f).isActive());
        assertFalse(token(p.refresh()).isRevoked());
    }

    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldRollbackActivationAndRevocation(boolean accountOnly) throws Exception {
        var f=fixture(); var p=login(f.email()); legacyDisable(f,accountOnly);
        long v=version(f.email());
        transactions.executeWithoutResult(t->{
            if(accountOnly) accountService.activateAccount(f.id(),f.owner());
            else employeeService.activateEmployee(f.id(),f.owner());
            assertEquals(v+1,version(f.email()));
            assertTrue(profileActive(f)); assertTrue(account(f).isActive());
            t.setRollbackOnly();
        });
        assertEquals(v,version(f.email()));
        assertEquals(accountOnly,profileActive(f)); assertEquals(!accountOnly,account(f).isActive());
        assertFalse(token(p.refresh()).isRevoked());
    }

    @Test void shouldRejectInactiveOwnerInProfileService() {
        var f=fixture(); legacyDisable(f,false);
        transactions.executeWithoutResult(t->{var u=users.findByEmail(f.owner()).orElseThrow();u.setActive(false);users.saveAndFlush(u);});
        assertThrows(com.berberapp.exception.ForbiddenException.class,()->employeeService.activateEmployee(f.id(),f.owner()));
        assertFalse(profileActive(f));
    }

    @Autowired private org.springframework.jdbc.core.JdbcTemplate jdbc;

    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldRollbackAfterDatabaseWriteFailure(boolean accountOnly) throws Exception {
        var f = fixture();
        var a = login(f.email());
        var b = login(f.email());
        legacyDisable(f, accountOnly);
        long v = version(f.email());
        String table = accountOnly ? "users" : "employees";
        long id = accountOnly ? account(f).getId() : f.id();
        String constraint = "test_activation_" + UUID.randomUUID().toString().replace("-", "");
        jdbc.execute("ALTER TABLE " + table + " ADD CONSTRAINT " + constraint
                + " CHECK (id <> " + id + " OR NOT active)");
        try {
            assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () -> {
                if (accountOnly) accountService.activateAccount(f.id(), f.owner());
                else employeeService.activateEmployee(f.id(), f.owner());
            });
            assertEquals(v, version(f.email()));
            assertEquals(accountOnly, profileActive(f));
            assertEquals(!accountOnly, account(f).isActive());
            assertFalse(token(a.refresh()).isRevoked());
            assertFalse(token(b.refresh()).isRevoked());
        } finally {
            jdbc.execute("ALTER TABLE " + table + " DROP CONSTRAINT " + constraint);
        }
    }

    private void legacyDisable(Fixture f,boolean accountOnly){
        transactions.executeWithoutResult(t->{
            if(accountOnly){ var u=account(f); u.setActive(false); users.saveAndFlush(u); }
            else { var e=employees.findById(f.id()).orElseThrow(); e.setActive(false); employees.saveAndFlush(e); }
        });
    }
    private void checkRole(String role,boolean accountOnly) throws Exception {
        var f=fixture(); String email=transactions.execute(t->createUser(role,false).getEmail()); rejected(f,login(email).access(),accountOnly,403,null);
    }
    private void rejected(Fixture f,String access,boolean accountOnly,int http,String code) throws Exception {
        var p=login(f.email()); legacyDisable(f,accountOnly); long v=version(f.email()); String password=account(f).getPassword();
        var result=activate(f,access,accountOnly).andExpect(status().is(http)); if(code!=null) result.andExpect(jsonPath("$.code").value(code));
        assertEquals(v,version(f.email())); assertEquals(password,account(f).getPassword());
        assertEquals(accountOnly,profileActive(f)); assertEquals(!accountOnly,account(f).isActive()); assertFalse(token(p.refresh()).isRevoked());
    }
    private ResultActions activate(Fixture f,String access,boolean accountOnly) throws Exception { return change(f,access,accountOnly,true); }
    private ResultActions change(Fixture f,String access,boolean accountOnly,boolean active) throws Exception {
        var request=patch("/api/owner/employees/"+f.id()+(accountOnly?"/account":"")+(active?"/activate":"/deactivate"));
        if(access!=null) request.header(HttpHeaders.AUTHORIZATION,"Bearer "+access); return mvc.perform(request);
    }
    private void unlink(Fixture f){ transactions.executeWithoutResult(t->{ var e=employees.findById(f.id()).orElseThrow(); e.setUser(null); employees.saveAndFlush(e); }); }
    private boolean profileActive(Fixture f){ return employees.findById(f.id()).orElseThrow().isActive(); }
    private Fixture otherEmployee(Fixture f){ return transactions.execute(t->{
        var original=employees.findById(f.id()).orElseThrow(); var account=createUser("EMPLOYEE",false); var e=new Employee();
        e.setName("Other Employee"); e.setPhone("05554443323"); e.setSpecialization("Sac Kesimi"); e.setActive(true); e.setBarberShop(original.getBarberShop()); e.setUser(account); employees.saveAndFlush(e); return new Fixture(e.getId(),f.owner(),account.getEmail());
    }); }
    private User account(Fixture f){ return users.findByEmail(f.email()).orElseThrow(); }
    private record Fixture(Long id,String owner,String email) {}
    private Fixture fixture() {
        return transactions.execute(status -> {
            User owner=createUser("BARBER_OWNER",false);
            User account=createUser("EMPLOYEE",false);
            BarberShop shop=new BarberShop();
            shop.setName("Activation Test Barber"); shop.setCity("Gumushane");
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
        User user=new User(); user.setName("Activation Test User");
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
