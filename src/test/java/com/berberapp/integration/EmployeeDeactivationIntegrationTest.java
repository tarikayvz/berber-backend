package com.berberapp.integration;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.math.BigDecimal;
import com.berberapp.enums.AppointmentStatus;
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
class EmployeeDeactivationIntegrationTest extends BaseIntegrationTest {
    private static final String PASSWORD = "TestPassword123!";
    private static final String LOGOUT = "/api/auth/logout";
    
    @Autowired private com.berberapp.repository.AppointmentRepository appointments;
    @Autowired private com.berberapp.repository.BarberServiceRepository services;
    @Autowired private org.springframework.security.crypto.password.PasswordEncoder encoder;
    @Autowired private MockMvc mvc;
    @Autowired private RefreshTokenRepository tokens;
    @Autowired private UserRepository users;
    @Autowired private EmployeeRepository employees;
    @Autowired private BarberShopRepository shops;
    @Autowired private TransactionTemplate transactions;

    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldDeactivateAndRevokeAllFamilies(boolean accountOnly) throws Exception {
        var f=fixture(); var a=login(f.email()); var b=login(f.email()); var c=rotate(b.refresh());
        long v=version(f.email()); String password=account(f).getPassword();
        var result=disable(f,login(f.owner()).access(),accountOnly).andExpect(status().isOk());
        if(accountOnly) result.andExpect(jsonPath("$.accountActive").value(false)).andExpect(jsonPath("$.employeeActive").value(true)).andExpect(jsonPath("$.loginAllowed").value(false));
        else result.andExpect(jsonPath("$.active").value(false));
        assertEquals(accountOnly,profileActive(f)); assertEquals(!accountOnly,account(f).isActive());
        assertEquals(v+1,version(f.email())); assertEquals(password,account(f).getPassword()); assertFalse(account(f).isPasswordChangeRequired());
        var rows=tokens.findAllByUser_IdOrderByIdAsc(account(f).getId()); assertEquals(3,rows.size());
        rows.forEach(t->assertRevoked(t,RefreshTokenRevocationReason.ACCOUNT_DISABLED));
        for(var p:java.util.List.of(a,b,c)){ notifications(p.access()).andExpect(status().isUnauthorized()); rejectedRefresh(p.refresh()); }
        loginRequest(f.email(),PASSWORD).andExpect(status().isUnauthorized());
    }
    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldBeIdempotent(boolean accountOnly) throws Exception {
        var f=fixture(); var p=login(f.email()); var o=login(f.owner()); long v=version(f.email());
        disable(f,o.access(),accountOnly).andExpect(status().isOk()); var at=token(p.refresh()).getRevokedAt();
        disable(f,o.access(),accountOnly).andExpect(status().isOk()); disable(f,o.access(),accountOnly).andExpect(status().isOk());
        assertEquals(v+1,version(f.email())); assertEquals(at,token(p.refresh()).getRevokedAt()); assertRevoked(p.refresh(),RefreshTokenRevocationReason.ACCOUNT_DISABLED);
    }
    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldPreservePreviousRevocation(boolean accountOnly) throws Exception {
        var f=fixture(); var a=login(f.email()); var b=login(f.email()); logout(a.refresh()).andExpect(status().isOk()); var at=token(a.refresh()).getRevokedAt();
        disable(f,login(f.owner()).access(),accountOnly).andExpect(status().isOk());
        assertRevoked(a.refresh(),RefreshTokenRevocationReason.LOGOUT); assertEquals(at,token(a.refresh()).getRevokedAt()); assertRevoked(b.refresh(),RefreshTokenRevocationReason.ACCOUNT_DISABLED);
    }
    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldPreserveOwnerAndOtherEmployee(boolean accountOnly) throws Exception {
        var f=fixture(); var other=otherEmployee(f); var o=login(f.owner()); var p=login(other.email()); long ov=version(f.owner()), pv=version(other.email());
        disable(f,o.access(),accountOnly).andExpect(status().isOk());
        assertEquals(ov,version(f.owner())); assertEquals(pv,version(other.email()));
        for(var session:java.util.List.of(o,p)){ assertFalse(token(session.refresh()).isRevoked()); notifications(session.access()).andExpect(status().isOk()); rotate(session.refresh()); }
    }
    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldRejectForeignOwner(boolean accountOnly) throws Exception { var f=fixture(); rejected(f,login(fixture().owner()).access(),accountOnly,404,"EMPLOYEE_NOT_FOUND"); }
    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldRequireJwt(boolean accountOnly) throws Exception { rejected(fixture(),null,accountOnly,401,null); }
    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldRejectInvalidJwt(boolean accountOnly) throws Exception { rejected(fixture(),"invalid",accountOnly,401,null); }
    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldRejectCustomer(boolean accountOnly) throws Exception { checkRole("CUSTOMER",accountOnly); }
    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldRejectAdmin(boolean accountOnly) throws Exception { checkRole("ADMIN",accountOnly); }
    @ParameterizedTest @ValueSource(booleans={true,false})
    void shouldRejectEmployee(boolean accountOnly) throws Exception { var f=fixture(); rejected(f,login(f.email()).access(),accountOnly,403,null); }
    @Test void shouldBlockProfileDeactivationWithAppointment() throws Exception {
        var f=fixture(); createAppointment(f); rejected(f,login(f.owner()).access(),false,409,"ACTIVE_APPOINTMENTS_EXIST");
    }
    @Test void shouldAllowAccountDeactivationWithAppointment() throws Exception {
        var f=fixture(); createAppointment(f); var p=login(f.email()); disable(f,login(f.owner()).access(),true).andExpect(status().isOk());
        assertTrue(profileActive(f)); assertFalse(account(f).isActive()); assertRevoked(p.refresh(),RefreshTokenRevocationReason.ACCOUNT_DISABLED);
    }
    @Test void shouldDeactivateProfileWithoutAccount() throws Exception {
        var f=fixture(); unlink(f); disable(f,login(f.owner()).access(),false).andExpect(status().isOk()); assertFalse(profileActive(f));
    }
    @Test void shouldRejectMissingAccount() throws Exception {
        var f=fixture(); unlink(f); disable(f,login(f.owner()).access(),true).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("EMPLOYEE_ACCOUNT_NOT_FOUND")); assertTrue(profileActive(f));
    }
    private void unlink(Fixture f){ transactions.executeWithoutResult(t->{ var e=employees.findById(f.id()).orElseThrow(); e.setUser(null); employees.saveAndFlush(e); }); }
    private boolean profileActive(Fixture f){ return employees.findById(f.id()).orElseThrow().isActive(); }
    private void checkRole(String role,boolean accountOnly) throws Exception { var f=fixture(); String email=transactions.execute(t->createUser(role,false).getEmail()); rejected(f,login(email).access(),accountOnly,403,null); }
    private void rejected(Fixture f,String access,boolean accountOnly,int http,String code) throws Exception {
        var p=login(f.email()); long v=version(f.email()); String h=account(f).getPassword();
        var result=disable(f,access,accountOnly).andExpect(status().is(http)); if(code!=null) result.andExpect(jsonPath("$.code").value(code));
        assertEquals(v,version(f.email())); assertEquals(h,account(f).getPassword()); assertTrue(profileActive(f)); assertTrue(account(f).isActive()); assertFalse(token(p.refresh()).isRevoked()); notifications(p.access()).andExpect(status().isOk());
    }
    private ResultActions disable(Fixture f,String access,boolean accountOnly) throws Exception {
        var request=patch("/api/owner/employees/"+f.id()+(accountOnly?"/account/deactivate":"/deactivate"));
        if(access!=null) request.header(HttpHeaders.AUTHORIZATION,"Bearer "+access); return mvc.perform(request);
    }
    private Fixture otherEmployee(Fixture f){ return transactions.execute(t->{
        var original=employees.findById(f.id()).orElseThrow(); var account=createUser("EMPLOYEE",false); var e=new Employee();
        e.setName("Other Employee"); e.setPhone("05554443323"); e.setSpecialization("Sac Kesimi"); e.setActive(true); e.setBarberShop(original.getBarberShop()); e.setUser(account); employees.saveAndFlush(e); return new Fixture(e.getId(),f.owner(),account.getEmail());
    }); }
    private void createAppointment(Fixture f){ transactions.executeWithoutResult(t->{
        var e=employees.findById(f.id()).orElseThrow(); var shop=e.getBarberShop(); var customer=createUser("CUSTOMER",false);
        var service=new BarberService(); service.setName("Sac Kesimi"); service.setDescription("Test Hizmeti"); service.setPrice(new BigDecimal("300.00")); service.setDurationMinutes(30); service.setActive(true); service.setBarberShop(shop); services.saveAndFlush(service);
        var a=new Appointment(); a.setCustomer(customer); a.setEmployee(e); a.setBarberShop(shop); a.setService(service); a.setServiceName("Sac Kesimi"); a.setTotalPrice(new BigDecimal("300.00")); a.setDurationMinutes(30);
        var start=LocalDateTime.now(ZoneId.of("Europe/Istanbul")).plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0); a.setStartDateTime(start); a.setEndDateTime(start.plusMinutes(30)); a.setStatus(AppointmentStatus.CONFIRMED); a.setCustomerNote("Deactivation test"); appointments.saveAndFlush(a);
    }); }
    private User account(Fixture f){ return users.findByEmail(f.email()).orElseThrow(); }
    private record Fixture(Long id,String owner,String email) {}
    private Fixture fixture() {
        return transactions.execute(status -> {
            User owner=createUser("BARBER_OWNER",false);
            User account=createUser("EMPLOYEE",false);
            BarberShop shop=new BarberShop();
            shop.setName("Deactivation Test Barber"); shop.setCity("Gumushane");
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
        User user=new User(); user.setName("Deactivation Test User");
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
