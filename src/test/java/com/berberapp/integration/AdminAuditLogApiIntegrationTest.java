package com.berberapp.integration;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import com.berberapp.entity.AuditLog;
import com.berberapp.entity.User;
import com.berberapp.entity.Employee;
import com.berberapp.entity.BarberShop;
import com.berberapp.enums.AuditAction;
import com.berberapp.enums.AuditOutcome;
import com.berberapp.repository.*;
import com.berberapp.security.JwtService;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
@Transactional
class AdminAuditLogApiIntegrationTest extends BaseIntegrationTest {
    private static final String URL = "/api/admin/audit-logs";
    private static final Instant TIME = Instant.parse("2026-01-01T10:00:00Z");
    @Autowired private MockMvc mvc;
    @Autowired private AuditLogRepository audit;
    @Autowired private UserRepository users;
    @Autowired private BarberShopRepository shops;
    @Autowired private EmployeeRepository employees;
    @Autowired private PasswordEncoder encoder;
    @Autowired private JwtService jwt;
    private String adminToken;
    private String requestId;
    private User customer;
    private AuditLog first, second, third;

    @BeforeEach void setup() {
        adminToken = jwt.generateToken(user("ADMIN"));
        customer = user("CUSTOMER");
        requestId = UUID.randomUUID().toString();
        first = row(AuditAction.LOGIN_SUCCESS, AuditOutcome.SUCCESS, TIME);
        second = row(AuditAction.LOGIN_SUCCESS, AuditOutcome.SUCCESS, TIME);
        third = row(AuditAction.LOGIN_FAILED, AuditOutcome.FAILURE, TIME.plusSeconds(60));
    }
    private User user(String role) {
        User u = new User();
        u.setName("Audit Test"); u.setEmail(UUID.randomUUID()+"@example.com");
        u.setPassword(encoder.encode("TestPassword123!")); u.setPhone("05551234567");
        u.setRole(role); u.setActive(true); u.setPasswordChangeRequired(false);
        return users.saveAndFlush(u);
    }
    private String token(String role) {
        User u = user(role);
        if (role.equals("EMPLOYEE")) {
            BarberShop shop = new BarberShop();
            shop.setName("Audit Test Shop"); shop.setCity("Samsun"); shop.setDistrict("Atakum");
            shop.setAddress("Test Address"); shop.setPhone("05551234567"); shop.setOwner(user("BARBER_OWNER"));
            shops.saveAndFlush(shop);
            Employee e = new Employee(); e.setName("Audit Employee"); e.setPhone("05559876543");
            e.setSpecialization("Sac Kesimi"); e.setActive(true); e.setBarberShop(shop); e.setUser(u);
            employees.saveAndFlush(e);
        }
        return jwt.generateToken(u);
    }
    private AuditLog row(AuditAction action, AuditOutcome outcome, Instant time) {
        return audit.saveAndFlush(new AuditLog(customer.getId(), "CUSTOMER", action, outcome,
            "USER", customer.getId(), requestId, outcome == AuditOutcome.FAILURE ? "INVALID_CREDENTIALS" : null, time));
    }
    private MockHttpServletRequestBuilder admin(String path) {
        return get(path).header("Authorization", "Bearer " + adminToken);
    }
    @Test void defaultPageAndStableOrdering() throws Exception {
        mvc.perform(admin(URL).param("requestId", requestId)).andExpect(status().isOk())
            .andExpect(jsonPath("$.page").value(0)).andExpect(jsonPath("$.size").value(20))
            .andExpect(jsonPath("$.totalElements").value(3)).andExpect(jsonPath("$.totalPages").value(1))
            .andExpect(jsonPath("$.first").value(true)).andExpect(jsonPath("$.last").value(true))
            .andExpect(jsonPath("$.content[0].id").value(third.getId()))
            .andExpect(jsonPath("$.content[1].id").value(second.getId()))
            .andExpect(jsonPath("$.content[2].id").value(first.getId()));
    }
    @Test void pagination() throws Exception {
        mvc.perform(admin(URL).param("requestId",requestId).param("page","1").param("size","2"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(3))
            .andExpect(jsonPath("$.totalPages").value(2)).andExpect(jsonPath("$.first").value(false))
            .andExpect(jsonPath("$.last").value(true)).andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].id").value(first.getId()));
    }
    @Test void combinedFiltersAndExclusiveEnd() throws Exception {
        mvc.perform(admin(URL).param("requestId",requestId).param("actorUserId",customer.getId().toString())
            .param("actorRole","CUSTOMER").param("action","LOGIN_SUCCESS").param("outcome","SUCCESS")
            .param("targetType","USER").param("targetId",customer.getId().toString())
            .param("startDate",TIME.toString()).param("endDate",TIME.plusSeconds(60).toString()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(admin(URL).param("requestId",requestId).param("startDate",TIME.toString())
            .param("endDate",TIME.plusSeconds(60).toString()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2));
    }
    @Test void failureFilter() throws Exception {
        mvc.perform(admin(URL).param("requestId",requestId).param("outcome","FAILURE"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].id").value(third.getId()));
    }
    @Test void emptyResult() throws Exception {
        mvc.perform(admin(URL).param("requestId",UUID.randomUUID().toString()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0))
            .andExpect(jsonPath("$.content.length()").value(0));
    }
    @Test void detail() throws Exception {
        mvc.perform(admin(URL+"/"+third.getId())).andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(third.getId())).andExpect(jsonPath("$.actorUserId").value(customer.getId()))
            .andExpect(jsonPath("$.actorRole").value("CUSTOMER")).andExpect(jsonPath("$.action").value("LOGIN_FAILED"))
            .andExpect(jsonPath("$.outcome").value("FAILURE")).andExpect(jsonPath("$.targetType").value("USER"))
            .andExpect(jsonPath("$.targetId").value(customer.getId())).andExpect(jsonPath("$.requestId").value(requestId))
            .andExpect(jsonPath("$.reasonCode").value("INVALID_CREDENTIALS")).andExpect(jsonPath("$.createdAt").exists());
    }
    @Test void missingDetail() throws Exception {
        mvc.perform(admin(URL+"/"+Long.MAX_VALUE)).andExpect(status().isNotFound());
    }
    @Test void anonymousDenied() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mvc.perform(get(URL+"/"+first.getId())).andExpect(status().isUnauthorized());
    }
    @ParameterizedTest @ValueSource(strings={"CUSTOMER","BARBER_OWNER","EMPLOYEE"})
    void nonAdminDenied(String role) throws Exception {
        String access = token(role);
        mvc.perform(get(URL).header("Authorization","Bearer "+access)).andExpect(status().isForbidden());
        mvc.perform(get(URL+"/"+first.getId()).header("Authorization","Bearer "+access)).andExpect(status().isForbidden());
    }
    @ParameterizedTest @ValueSource(strings={"page=-1","size=0","size=101","page=100001","actorUserId=0","targetId=-1","actorRole=customer","targetType=bad type","action=UNKNOWN","outcome=UNKNOWN","requestId=invalid","startDate=invalid"})
    void invalidFilter(String pair) throws Exception {
        String[] parts=pair.split("=",2);
        mvc.perform(admin(URL).param(parts[0],parts[1])).andExpect(status().isBadRequest());
    }
    @Test void invalidDateRange() throws Exception {
        mvc.perform(admin(URL).param("startDate",TIME.toString()).param("endDate",TIME.toString()))
            .andExpect(status().isBadRequest());
    }
    @Test void invalidDetailId() throws Exception {
        mvc.perform(admin(URL+"/0")).andExpect(status().isBadRequest());
    }
}
