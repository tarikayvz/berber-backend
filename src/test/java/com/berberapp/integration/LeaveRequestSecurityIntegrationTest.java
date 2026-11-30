package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import com.berberapp.entity.User;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeLeave;
import com.berberapp.entity.EmployeeLeaveRequest;
import com.berberapp.enums.LeaveType;
import com.berberapp.enums.LeaveRequestStatus;
import com.berberapp.repository.UserRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.EmployeeLeaveRequestRepository;
import com.berberapp.repository.EmployeeLeaveRepository;
import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Transactional
class LeaveRequestSecurityIntegrationTest extends BaseIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private BarberShopRepository barberShopRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private EmployeeLeaveRequestRepository requestRepository;
    @Autowired private EmployeeLeaveRepository leaveRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;
    @Autowired private EntityManager entityManager;
    private static final String EMP = "/api/employee/leave-requests";
    private static final String OWN = "/api/owner/leave-requests";
    private User owner, account, otherAccount, externalOwner, externalAccount;
    private Employee otherEmployee, externalEmployee;
    private Employee employee;
    private LocalDateTime start;
    @BeforeEach
    void setUp() {
        owner = user("Owner", "BARBER_OWNER");
        account = user("Mehmet Yilmaz", "EMPLOYEE");
        BarberShop shop = new BarberShop();
        shop.setName("Test Barber");
        shop.setCity("Samsun");
        shop.setDistrict("Atakum");
        shop.setAddress("Test No 10");
        shop.setPhone("05550001122");
        shop.setDescription("Test");
        shop.setOwner(owner);
        barberShopRepository.saveAndFlush(shop);
        employee = new Employee();
        employee.setName(account.getName());
        employee.setPhone("05551234567");
        employee.setSpecialization("Sac Kesimi");
        employee.setDescription("Test");
        employee.setActive(true);
        employee.setBarberShop(shop);
        employee.setUser(account);
        employeeRepository.saveAndFlush(employee);
        otherAccount = user("Other", "EMPLOYEE");
        otherEmployee = linkedEmployee(otherAccount, shop);
        externalOwner = user("External owner", "BARBER_OWNER");
        BarberShop externalShop = new BarberShop();
        externalShop.setName("External shop"); externalShop.setCity("Samsun");
        externalShop.setDistrict("Atakum"); externalShop.setAddress("Other address");
        externalShop.setPhone("05550001123"); externalShop.setOwner(externalOwner);
        barberShopRepository.saveAndFlush(externalShop);
        externalAccount = user("External", "EMPLOYEE");
        externalEmployee = linkedEmployee(externalAccount, externalShop);
        start = LocalDate.now(ZoneId.of("Europe/Istanbul")).plusDays(3).atTime(10, 0);
    }

    private User user(String name, String role) {
        User u = new User();
        u.setName(name);
        u.setEmail(UUID.randomUUID() + "@example.com");
        u.setPhone("05551234567");
        u.setPassword(passwordEncoder.encode("TestPassword123!"));
        u.setRole(role);
        u.setActive(true);
        u.setPasswordChangeRequired(false);
        return userRepository.saveAndFlush(u);
    }
    private String token(User u) { return "Bearer " + jwtService.generateToken(u); }
    private String body(String reason) {
        return """
                {"leaveType":"HOURLY_LEAVE","startDateTime":"%s","endDateTime":"%s","reason":"%s"}
                """.formatted(start, start.plusHours(1), reason);
    }
    private ResultActions createAction(String reason) throws Exception {
        return mockMvc.perform(post(EMP).header(HttpHeaders.AUTHORIZATION, token(account))
                .contentType(MediaType.APPLICATION_JSON).content(body(reason)));
    }
    private Long create() throws Exception {
        Number id = JsonPath.read(createAction("Test").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }
    private ResultActions update(Long id, String reason) throws Exception {
        return mockMvc.perform(put(EMP + "/" + id).header(HttpHeaders.AUTHORIZATION, token(account))
                .contentType(MediaType.APPLICATION_JSON).content(body(reason)));
    }
    private ResultActions action(String path, User actor) throws Exception {
        return mockMvc.perform(patch(path).header(HttpHeaders.AUTHORIZATION, token(actor)));
    }
    private ResultActions reject(Long id) throws Exception {
        return mockMvc.perform(patch(OWN + "/" + id + "/reject")
                .header(HttpHeaders.AUTHORIZATION, token(owner)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"rejectionReason\":\"Test ret\"}"));
    }
    private void refresh() { entityManager.flush(); entityManager.clear(); }
    private EmployeeLeaveRequest request(Long id) { return requestRepository.findById(id).orElseThrow(); }

    private ResultActions postBody(String json) throws Exception {
        return mockMvc.perform(post(EMP).header(HttpHeaders.AUTHORIZATION, token(account))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }
    private ResultActions read(String suffix) throws Exception {
        return mockMvc.perform(get(EMP + suffix).header(HttpHeaders.AUTHORIZATION, token(account)));
    }
    private void actualLeave() {
        EmployeeLeave leave = new EmployeeLeave();
        leave.setEmployee(employee);
        leave.setLeaveType(LeaveType.HOURLY_LEAVE);
        leave.setStartDateTime(start);
        leave.setEndDateTime(start.plusHours(1));
        leaveRepository.saveAndFlush(leave);
    }
    private void approve(Long id) throws Exception {
        action(OWN + "/" + id + "/approve", owner).andExpect(status().isOk());
    }
    private void cancel(Long id) throws Exception {
        action(EMP + "/" + id + "/cancel", account).andExpect(status().isOk());
    }

    private Employee linkedEmployee(User u, BarberShop shop) {
        Employee e = new Employee(); e.setName(u.getName()); e.setPhone(u.getPhone());
        e.setSpecialization("Sac Kesimi"); e.setDescription("Test"); e.setActive(true);
        e.setBarberShop(shop); e.setUser(u); return employeeRepository.saveAndFlush(e);
    }
    private ResultActions getAs(String path, User actor) throws Exception {
        return mockMvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, token(actor)));
    }
    private ResultActions putAs(Long id, User actor) throws Exception {
        return mockMvc.perform(put(EMP+"/"+id).header(HttpHeaders.AUTHORIZATION, token(actor))
                .contentType(MediaType.APPLICATION_JSON).content(body("Unauthorized change")));
    }
    private ResultActions rejectAs(Long id, User actor) throws Exception {
        return mockMvc.perform(patch(OWN+"/"+id+"/reject").header(HttpHeaders.AUTHORIZATION, token(actor))
                .contentType(MediaType.APPLICATION_JSON).content("{\"rejectionReason\":\"Test\"}"));
    }
    private Long seed(Employee e) {
        EmployeeLeaveRequest r = new EmployeeLeaveRequest(); r.setEmployee(e);
        r.setLeaveType(LeaveType.HOURLY_LEAVE); r.setStartDateTime(start);
        r.setEndDateTime(start.plusHours(1)); r.setReason("Original");
        r.setStatus(LeaveRequestStatus.PENDING); return requestRepository.saveAndFlush(r).getId();
    }
    // JWT: 5
    @ParameterizedTest @ValueSource(strings={EMP,OWN,OWN+"/pending",OWN+"/statistics"})
    void rejectsMissingToken(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
    }
    @Test void rejectsInvalidToken() throws Exception {
        mockMvc.perform(get(EMP).header(HttpHeaders.AUTHORIZATION,"Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }
    // Roles: 6
    @ParameterizedTest @CsvSource({"CUSTOMER,employee","ADMIN,employee","BARBER_OWNER,employee",
            "CUSTOMER,owner","ADMIN,owner","EMPLOYEE,owner"})
    void rejectsWrongRole(String role, String target) throws Exception {
        User actor = role.equals("EMPLOYEE") ? account : user("Role test",role);
        getAs(target.equals("employee") ? EMP : OWN,actor).andExpect(status().isForbidden());
    }
    // Employee isolation: 6
    @ParameterizedTest @ValueSource(booleans={false,true})
    void excludesForeignRequestsFromList(boolean external) throws Exception {
        Long ownId=seed(employee); seed(external ? externalEmployee : otherEmployee);
        getAs(EMP,account).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(ownId));
    }
    @ParameterizedTest @ValueSource(booleans={false,true})
    void rejectsForeignDetail(boolean external) throws Exception {
        getAs(EMP+"/"+seed(external ? externalEmployee : otherEmployee),account)
                .andExpect(status().isNotFound());
    }
    @Test void rejectsOtherEmployeeUpdate() throws Exception {
        putAs(seed(otherEmployee),account).andExpect(status().isNotFound());
    }
    @Test void rejectsExternalEmployeeCancel() throws Exception {
        action(EMP+"/"+seed(externalEmployee)+"/cancel",account).andExpect(status().isNotFound());
    }
    // Tenant isolation: 6
    @ParameterizedTest @ValueSource(strings={"","/pending"})
    void ownerListExcludesExternalTenant(String suffix) throws Exception {
        Long id=seed(employee); seed(externalEmployee);
        getAs(OWN+suffix,owner).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id));
    }
    @Test void rejectsExternalOwnerDetail() throws Exception {
        getAs(OWN+"/"+seed(employee),externalOwner).andExpect(status().isNotFound());
    }
    @Test void rejectsExternalOwnerApproval() throws Exception {
        action(OWN+"/"+seed(employee)+"/approve",externalOwner).andExpect(status().isNotFound());
    }
    @Test void rejectsExternalOwnerRejection() throws Exception {
        rejectAs(seed(employee),externalOwner).andExpect(status().isNotFound());
    }
    @Test void rejectsExternalShopFilter() throws Exception {
        getAs(OWN+"?shopId="+externalEmployee.getBarberShop().getId(),owner).andExpect(status().isNotFound());
    }
    // Account security: 5
    @Test void rejectsInactiveAccount() throws Exception {
        account.setActive(false); userRepository.saveAndFlush(account);
        getAs(EMP,account).andExpect(status().isUnauthorized());
    }
    @Test void rejectsInactiveEmployee() throws Exception {
        employee.setActive(false); employeeRepository.saveAndFlush(employee);
        getAs(EMP,account).andExpect(status().isUnauthorized());
    }
    @Test void rejectsForcedPasswordChange() throws Exception {
        account.setPasswordChangeRequired(true); userRepository.saveAndFlush(account);
        getAs(EMP,account).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
    }
    @Test void rejectsStaleToken() throws Exception {
        String old=token(account); account.incrementTokenVersion(); userRepository.saveAndFlush(account);
        mockMvc.perform(get(EMP).header(HttpHeaders.AUTHORIZATION,old)).andExpect(status().isUnauthorized());
        getAs(EMP,account).andExpect(status().isOk());
    }
    @Test void rejectsUnlinkedAccount() throws Exception {
        getAs(EMP,user("Unlinked","EMPLOYEE")).andExpect(status().isUnauthorized());
    }
    // Side effects: 2
    @Test void forbiddenApprovalDoesNotCreateLeave() throws Exception {
        Long id=seed(employee);
        action(OWN+"/"+id+"/approve",externalOwner).andExpect(status().isNotFound());
        refresh(); assertEquals(LeaveRequestStatus.PENDING,request(id).getStatus());
        assertNull(request(id).getApprovedLeave()); assertTrue(leaveRepository.findByEmployeeId(employee.getId()).isEmpty());
    }
    @Test void forbiddenUpdateDoesNotChangeRequest() throws Exception {
        Long id=seed(otherEmployee); putAs(id,account).andExpect(status().isNotFound());
        refresh(); assertEquals("Original",request(id).getReason());
        assertEquals(LeaveRequestStatus.PENDING,request(id).getStatus());
    }
}
