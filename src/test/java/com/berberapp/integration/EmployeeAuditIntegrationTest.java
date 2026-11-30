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
import com.berberapp.enums.*;
import com.berberapp.repository.AuditLogRepository;
import com.berberapp.repository.RefreshTokenRepository;
import com.berberapp.repository.UserRepository;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class EmployeeAuditIntegrationTest extends BaseIntegrationTest {
    private static final String PASSWORD = "TestPassword123!";
    private static final String LOGOUT = "/api/auth/logout";
    
    @Autowired private org.springframework.security.crypto.password.PasswordEncoder encoder;
    @Autowired private MockMvc mvc;
    @Autowired private RefreshTokenRepository tokens;
    @Autowired private UserRepository users;
    @Autowired private EmployeeRepository employees;
    @Autowired private BarberShopRepository shops;
    @Autowired private TransactionTemplate transactions;

    @Autowired private AuditLogRepository audit;
    private static final String NEXT = "NewPassword456!";
    private Long userId(String email) { return users.findByEmail(email).orElseThrow().getId(); }
    private void event(String email, String role, AuditAction action, String type, Long id, int count) {
        var rows = audit.findAll((root,q,cb) -> cb.and(cb.equal(root.get("actorUserId"),userId(email)),cb.equal(root.get("action"),action),cb.equal(root.get("targetId"),id),cb.equal(root.get("targetType"),type)));
        assertEquals(count,rows.size());
        for(var row:rows) { assertEquals(role,row.getActorRole()); assertEquals(AuditOutcome.SUCCESS,row.getOutcome()); assertNotNull(row.getCreatedAt()); assertNull(row.getReasonCode()); }
    }
    private void ownerEvent(Fixture f, AuditAction action,String type,Long id,int count) { event(f.owner(),"BARBER_OWNER",action,type,id,count); }
    private ResultActions mutation(Fixture f,String suffix,String access) throws Exception {
        return mvc.perform(patch("/api/owner/employees/"+f.id()+suffix).header(HttpHeaders.AUTHORIZATION,"Bearer "+access));
    }
    @ParameterizedTest @ValueSource(booleans={true,false})
    void lifecycleAuditedOnce(boolean accountOnly) throws Exception {
        var f=fixture(); var access=login(f.owner()).access(); String prefix=accountOnly?"/account":"";
        for(int i=0;i<2;i++) mutation(f,prefix+"/deactivate",access).andExpect(status().isOk());
        for(int i=0;i<2;i++) mutation(f,prefix+"/activate",access).andExpect(status().isOk());
        String type=accountOnly?"USER":"EMPLOYEE"; Long id=accountOnly?userId(f.email()):f.id();
        ownerEvent(f,accountOnly?AuditAction.ACCOUNT_DISABLED:AuditAction.EMPLOYEE_DEACTIVATED,type,id,1);
        ownerEvent(f,accountOnly?AuditAction.ACCOUNT_ACTIVATED:AuditAction.EMPLOYEE_ACTIVATED,type,id,1);
    }
    @Test void passwordResetAudited() throws Exception {
        var f=fixture(); mvc.perform(patch("/api/owner/employees/"+f.id()+"/account/reset-password").header(HttpHeaders.AUTHORIZATION,"Bearer "+login(f.owner()).access()).contentType(MediaType.APPLICATION_JSON).content("{\"temporaryPassword\":\""+NEXT+"\"}")).andExpect(status().isOk());
        ownerEvent(f,AuditAction.PASSWORD_RESET,"USER",userId(f.email()),1);
    }
    @Test void ownPasswordChangeAudited() throws Exception {
        var f=fixture(); mvc.perform(patch("/api/employee/change-password").header(HttpHeaders.AUTHORIZATION,"Bearer "+login(f.email()).access()).contentType(MediaType.APPLICATION_JSON).content("{\"currentPassword\":\""+PASSWORD+"\",\"newPassword\":\""+NEXT+"\",\"confirmPassword\":\""+NEXT+"\"}")).andExpect(status().isNoContent());
        event(f.email(),"EMPLOYEE",AuditAction.PASSWORD_CHANGED,"USER",userId(f.email()),1);
    }
    @Test void foreignOwnerCannotCreateSuccessAudit() throws Exception {
        var f=fixture(); var other=fixture(); mutation(f,"/deactivate",login(other.owner()).access()).andExpect(status().isNotFound());
        ownerEvent(other,AuditAction.EMPLOYEE_DEACTIVATED,"EMPLOYEE",f.id(),0);
    }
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
    private Pair pair(ResultActions result) throws Exception {
        String json = result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String access = JsonPath.read(json, "$.token"); String refresh = JsonPath.read(json, "$.refreshToken");
        assertNotNull(access); assertNotNull(refresh); assertFalse(access.isBlank()); assertFalse(refresh.isBlank());
        return new Pair(access, refresh);
    }
    private record Pair(String access,String refresh) {}
}
