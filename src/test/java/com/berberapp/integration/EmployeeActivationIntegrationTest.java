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
class EmployeeActivationIntegrationTest extends BaseIntegrationTest {
    private static final String PASSWORD = "TestPassword123!";
    private static final String LOGOUT = "/api/auth/logout";
    
    @Autowired private org.springframework.security.crypto.password.PasswordEncoder encoder;
    @Autowired private MockMvc mvc;
    @Autowired private RefreshTokenRepository tokens;
    @Autowired private UserRepository users;
    @Autowired private EmployeeRepository employees;
    @Autowired private BarberShopRepository shops;
    @Autowired private TransactionTemplate transactions;

    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldActivateAfterNormalDeactivation(boolean accountOnly) throws Exception {
        var f=fixture(); var old=login(f.email()); var owner=login(f.owner());
        long v=version(f.email()); String password=account(f).getPassword();
        change(f,owner.access(),accountOnly,false).andExpect(status().isOk());
        var revokedAt=token(old.refresh()).getRevokedAt();
        assertNotNull(revokedAt);
        assertEquals(v+1,version(f.email()));
        loginRequest(f.email(),PASSWORD).andExpect(status().isUnauthorized());
        activate(f,owner.access(),accountOnly).andExpect(status().isOk());
        assertTrue(profileActive(f)); assertTrue(account(f).isActive());
        assertEquals(v+2,version(f.email())); assertEquals(password,account(f).getPassword());
        assertFalse(account(f).isPasswordChangeRequired());
        assertEquals(revokedAt,token(old.refresh()).getRevokedAt());
        assertRevoked(old.refresh(),RefreshTokenRevocationReason.ACCOUNT_DISABLED);
        notifications(old.access()).andExpect(status().isUnauthorized()); rejectedRefresh(old.refresh());
        var fresh=login(f.email()); notifications(fresh.access()).andExpect(status().isOk()); rotate(fresh.refresh());
    }

    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldRevokeLegacySessionsOnActivation(boolean accountOnly) throws Exception {
        var f=fixture(); var a=login(f.email()); var b=login(f.email()); var c=rotate(b.refresh());
        var previous=login(f.email()); logout(previous.refresh()).andExpect(status().isOk());
        var previousAt=token(previous.refresh()).getRevokedAt(); long v=version(f.email());
        legacyDisable(f,accountOnly);
        assertEquals(v,version(f.email()));
        for(var p:java.util.List.of(a,b,c)) assertFalse(token(p.refresh()).isRevoked());
        assertTrue(token(b.refresh()).isUsed());
        var result=activate(f,login(f.owner()).access(),accountOnly).andExpect(status().isOk());
        if(accountOnly) result.andExpect(jsonPath("$.accountActive").value(true)).andExpect(jsonPath("$.employeeActive").value(true));
        else result.andExpect(jsonPath("$.active").value(true));
        assertTrue(profileActive(f)); assertTrue(account(f).isActive()); assertEquals(v+1,version(f.email()));
        for(var p:java.util.List.of(a,b,c)) assertRevoked(p.refresh(),RefreshTokenRevocationReason.ACCOUNT_DISABLED);
        assertRevoked(previous.refresh(),RefreshTokenRevocationReason.LOGOUT);
        assertEquals(previousAt,token(previous.refresh()).getRevokedAt());
        for(var p:java.util.List.of(a,b,c)) { notifications(p.access()).andExpect(status().isUnauthorized()); rejectedRefresh(p.refresh()); }
        var fresh=login(f.email()); notifications(fresh.access()).andExpect(status().isOk()); rotate(fresh.refresh());
    }

    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldPreserveSessionsOnRepeatedActivation(boolean accountOnly) throws Exception {
        var f=fixture(); legacyDisable(f,accountOnly); var o=login(f.owner());
        activate(f,o.access(),accountOnly).andExpect(status().isOk());
        var p=login(f.email()); long v=version(f.email());
        activate(f,o.access(),accountOnly).andExpect(status().isOk());
        activate(f,o.access(),accountOnly).andExpect(status().isOk());
        assertEquals(v,version(f.email())); assertFalse(token(p.refresh()).isRevoked());
        notifications(p.access()).andExpect(status().isOk()); rotate(p.refresh());
    }

    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldPreserveOtherSessions(boolean accountOnly) throws Exception {
        var f=fixture(); var other=otherEmployee(f); var o=login(f.owner()); var p=login(other.email());
        long ov=version(f.owner()), pv=version(other.email()); legacyDisable(f,accountOnly);
        activate(f,o.access(),accountOnly).andExpect(status().isOk());
        assertEquals(ov,version(f.owner())); assertEquals(pv,version(other.email()));
        for(var session:java.util.List.of(o,p)){ assertFalse(token(session.refresh()).isRevoked()); notifications(session.access()).andExpect(status().isOk()); rotate(session.refresh()); }
    }

    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldRequireJwt(boolean accountOnly) throws Exception { rejected(fixture(),null,accountOnly,401,null); }
    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldRejectInvalidJwt(boolean accountOnly) throws Exception { rejected(fixture(),"invalid",accountOnly,401,null); }
    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldRejectForeignOwner(boolean accountOnly) throws Exception { rejected(fixture(),login(fixture().owner()).access(),accountOnly,404,"EMPLOYEE_NOT_FOUND"); }
    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldRejectCustomer(boolean accountOnly) throws Exception { checkRole("CUSTOMER",accountOnly); }
    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldRejectAdmin(boolean accountOnly) throws Exception { checkRole("ADMIN",accountOnly); }
    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldRejectEmployee(boolean accountOnly) throws Exception { var f=fixture(); rejected(f,login(otherEmployee(f).email()).access(),accountOnly,403,null); }

    @Test void shouldRejectAccountActivationForInactiveProfile() throws Exception {
        var f=fixture(); var p=login(f.email()); legacyDisable(f,true); legacyDisable(f,false); long v=version(f.email());
        activate(f,login(f.owner()).access(),true).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EMPLOYEE_INACTIVE"));
        assertFalse(profileActive(f)); assertFalse(account(f).isActive()); assertEquals(v,version(f.email())); assertFalse(token(p.refresh()).isRevoked());
    }
    @Test void shouldPreserveInactiveAccountWhenActivatingProfile() throws Exception {
        var f=fixture(); var p=login(f.email()); legacyDisable(f,true); legacyDisable(f,false); long v=version(f.email()); var o=login(f.owner());
        activate(f,o.access(),false).andExpect(status().isOk());
        assertTrue(profileActive(f)); assertFalse(account(f).isActive()); assertEquals(v+1,version(f.email()));
        assertRevoked(p.refresh(),RefreshTokenRevocationReason.ACCOUNT_DISABLED);
        loginRequest(f.email(),PASSWORD).andExpect(status().isUnauthorized());
        activate(f,o.access(),true).andExpect(status().isOk()); assertEquals(v+2,version(f.email())); login(f.email());
    }
    @Test void shouldActivateProfileWithoutAccount() throws Exception {
        var f=fixture(); unlink(f); legacyDisable(f,false); activate(f,login(f.owner()).access(),false).andExpect(status().isOk()); assertTrue(profileActive(f));
    }
    @Test void shouldRejectMissingAccount() throws Exception {
        var f=fixture(); unlink(f); activate(f,login(f.owner()).access(),true).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("EMPLOYEE_ACCOUNT_NOT_FOUND"));
    }
    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldPreservePasswordChangeRequirement(boolean accountOnly) throws Exception {
        var f=fixture(); transactions.executeWithoutResult(t->{ var u=account(f); u.setPasswordChangeRequired(true); users.saveAndFlush(u); });
        String password=account(f).getPassword(); legacyDisable(f,accountOnly);
        activate(f,login(f.owner()).access(),accountOnly).andExpect(status().isOk());
        assertTrue(account(f).isPasswordChangeRequired()); assertEquals(password,account(f).getPassword());
        var p=pair(loginRequest(f.email(),PASSWORD).andExpect(jsonPath("$.passwordChangeRequired").value(true)));
        var fresh=pair(refresh(p.refresh()).andExpect(jsonPath("$.passwordChangeRequired").value(true)));
        notifications(fresh.access()).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
    }
    @Test void shouldCommitRevocationWhenInactiveProfileRefreshIsRejected() throws Exception {
        var f=fixture(); var a=login(f.email()); var b=login(f.email()); legacyDisable(f,false);
        assertTrue(account(f).isActive()); assertFalse(token(a.refresh()).isRevoked()); assertFalse(token(b.refresh()).isRevoked());
        rejectedRefresh(a.refresh());
        assertRevoked(a.refresh(),RefreshTokenRevocationReason.ACCOUNT_DISABLED);
        assertRevoked(b.refresh(),RefreshTokenRevocationReason.ACCOUNT_DISABLED);
        assertFalse(profileActive(f));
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
