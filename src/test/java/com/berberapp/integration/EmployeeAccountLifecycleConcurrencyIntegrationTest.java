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
@org.junit.jupiter.api.Timeout(120)
class EmployeeAccountLifecycleConcurrencyIntegrationTest extends BaseIntegrationTest {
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
    void repeatedActivation(boolean accountOnly) throws Exception {
        var f=fixture(); var old=login(f.email()); var o=login(f.owner());
        long v=version(f.email()); legacyDisable(f,accountOnly);
        race(() -> activate(f,o.access(),accountOnly).andExpect(status().isOk()),
             () -> activate(f,o.access(),accountOnly).andExpect(status().isOk()));
        assertEquals(v+1,version(f.email()));
        assertTrue(profileActive(f)); assertTrue(account(f).isActive());
        assertRevoked(old.refresh(),RefreshTokenRevocationReason.ACCOUNT_DISABLED);
        notifications(old.access()).andExpect(status().isUnauthorized());
        rotate(login(f.email()).refresh());
    }

    @ParameterizedTest @ValueSource(booleans={true,false})
    void repeatedDeactivation(boolean accountOnly) throws Exception {
        var f=fixture(); var old=login(f.email()); var o=login(f.owner());
        long v=version(f.email());
        race(() -> change(f,o.access(),accountOnly,false).andExpect(status().isOk()),
             () -> change(f,o.access(),accountOnly,false).andExpect(status().isOk()));
        assertEquals(v+1,version(f.email()));
        assertEquals(accountOnly,profileActive(f)); assertEquals(!accountOnly,account(f).isActive());
        assertRevoked(old.refresh(),RefreshTokenRevocationReason.ACCOUNT_DISABLED);
        rejectedRefresh(old.refresh());
    }

    @ParameterizedTest @ValueSource(booleans={true,false})
    void refreshVersusDeactivation(boolean accountOnly) throws Exception {
        var f=fixture(); var old=login(f.email()); var o=login(f.owner());
        long v=version(f.email());
        var replacement=new java.util.concurrent.atomic.AtomicReference<Pair>();
        race(() -> change(f,o.access(),accountOnly,false).andExpect(status().isOk()),
             () -> { var result=refresh(old.refresh()); int code=result.andReturn().getResponse().getStatus();
                 assertTrue(code==200 || code==401,"Unexpected refresh status: "+code);
                 if(code==200) replacement.set(pair(result)); });
        assertEquals(v+1,version(f.email()));
        assertRevoked(old.refresh(),RefreshTokenRevocationReason.ACCOUNT_DISABLED);
        if(replacement.get()!=null){
            assertRevoked(replacement.get().refresh(),RefreshTokenRevocationReason.ACCOUNT_DISABLED);
            notifications(replacement.get().access()).andExpect(status().isUnauthorized());
            rejectedRefresh(replacement.get().refresh());
        }
        rejectedRefresh(old.refresh());
        loginRequest(f.email(),PASSWORD).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest @ValueSource(booleans={true,false})
    void activationVersusDeactivation(boolean accountOnly) throws Exception {
        var f=fixture(); var old=login(f.email()); var o=login(f.owner()); long v=version(f.email());
        race(() -> activate(f,o.access(),accountOnly).andExpect(status().isOk()),
             () -> change(f,o.access(),accountOnly,false).andExpect(status().isOk()));
        boolean active=accountOnly?account(f).isActive():profileActive(f);
        assertEquals(v+(active?2:1),version(f.email()));
        assertRevoked(old.refresh(),RefreshTokenRevocationReason.ACCOUNT_DISABLED);
        notifications(old.access()).andExpect(status().isUnauthorized());
        rejectedRefresh(old.refresh());
        if(active) rotate(login(f.email()).refresh());
        else loginRequest(f.email(),PASSWORD).andExpect(status().isUnauthorized());
    }

    @FunctionalInterface private interface Task { void run() throws Exception; }
    private void race(Task a, Task b) throws Exception {
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        var ready=new java.util.concurrent.CountDownLatch(2);
        var start=new java.util.concurrent.CountDownLatch(1);
        var futures=new java.util.ArrayList<java.util.concurrent.Future<?>>();
        try {
            for(Task task:java.util.List.of(a,b)) futures.add(pool.submit(() -> {
                ready.countDown(); assertTrue(start.await(20,java.util.concurrent.TimeUnit.SECONDS));
                task.run(); return null;
            }));
            assertTrue(ready.await(15,java.util.concurrent.TimeUnit.SECONDS)); start.countDown();
            long deadline=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(60);
            for(var future:futures) future.get(Math.max(1,deadline-System.nanoTime()),java.util.concurrent.TimeUnit.NANOSECONDS);
        } finally {
            start.countDown(); for(var future:futures) future.cancel(true);
            pool.shutdownNow(); assertTrue(pool.awaitTermination(10,java.util.concurrent.TimeUnit.SECONDS));
        }
    }

    private void legacyDisable(Fixture f,boolean accountOnly){
        transactions.executeWithoutResult(t->{
            if(accountOnly){ var u=account(f); u.setActive(false); users.saveAndFlush(u); }
            else { var e=employees.findById(f.id()).orElseThrow(); e.setActive(false); employees.saveAndFlush(e); }
        });
    }
    private ResultActions activate(Fixture f,String access,boolean accountOnly) throws Exception { return change(f,access,accountOnly,true); }
    private ResultActions change(Fixture f,String access,boolean accountOnly,boolean active) throws Exception {
        var request=patch("/api/owner/employees/"+f.id()+(accountOnly?"/account":"")+(active?"/activate":"/deactivate"));
        if(access!=null) request.header(HttpHeaders.AUTHORIZATION,"Bearer "+access); return mvc.perform(request);
    }
    private boolean profileActive(Fixture f){ return employees.findById(f.id()).orElseThrow().isActive(); }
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
