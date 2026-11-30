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
class EmployeeLeaveRequestApiIntegrationTest extends BaseIntegrationTest {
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
    private User owner, account;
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

    // CREATE: 10 cases
    @Test void createsPendingRequest() throws Exception {
        Long id = create(); refresh();
        assertEquals(LeaveRequestStatus.PENDING, request(id).getStatus());
        assertEquals(employee.getId(), request(id).getEmployee().getId());
        assertNull(request(id).getApprovedLeave());
        assertTrue(leaveRepository.findByEmployeeId(employee.getId()).isEmpty());
    }
    @Test void trimsReason() throws Exception {
        createAction("  Test  ").andExpect(status().isCreated()).andExpect(jsonPath("$.reason").value("Test"));
    }
    @Test void acceptsBlankReason() throws Exception {
        createAction("   ").andExpect(status().isCreated()).andExpect(jsonPath("$.reason").doesNotExist());
    }
    @ParameterizedTest @ValueSource(strings={"leaveType","startDateTime","endDateTime"})
    void rejectsMissingRequiredField(String field) throws Exception {
        postBody(body("Test").replaceFirst("\"" + field + "\":\"[^\"]*\"", "\"" + field + "\":null"))
                .andExpect(status().isBadRequest());
    }
    @Test void rejectsPastDate() throws Exception {
        start = start.minusDays(10);
        createAction("Test").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("LEAVE_REQUEST_IN_PAST"));
    }
    @Test void rejectsInvalidRange() throws Exception {
        postBody(body("Test").replace(start.plusHours(1).toString(), start.toString()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_LEAVE_DATE_RANGE"));
    }
    @Test void rejectsPendingOverlap() throws Exception {
        create(); createAction("Other").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("OVERLAPPING_LEAVE_REQUEST"));
    }
    @Test void rejectsActualLeaveOverlap() throws Exception {
        actualLeave(); createAction("Test").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("OVERLAPPING_EMPLOYEE_LEAVE"));
    }
    // LIST: 5 cases
    @Test void listsEmpty() throws Exception { read("").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0)); }
    @Test void listsOwnRequests() throws Exception {
        create(); start=start.plusDays(1); create(); read("").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
    }
    @Test void filtersPending() throws Exception {
        cancel(create()); create();
        read("?status=PENDING").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].status").value("PENDING"));
    }
    @Test void filtersCancelled() throws Exception {
        Long id=create(); cancel(id); create();
        read("?status=CANCELLED").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(id));
    }
    @Test void rejectsUnknownStatus() throws Exception { read("?status=UNKNOWN").andExpect(status().isBadRequest()); }
    // DETAIL: 3 cases
    @Test void returnsDetail() throws Exception {
        Long id=create(); read("/"+id).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id)).andExpect(jsonPath("$.employeeId").value(employee.getId()));
    }
    @Test void missingDetail() throws Exception { read("/"+Long.MAX_VALUE).andExpect(status().isNotFound()); }
    @Test void invalidDetailId() throws Exception { read("/0").andExpect(status().isBadRequest()); }
    // UPDATE: 7 cases
    @Test void updatesReason() throws Exception {
        Long id=create(); update(id,"Changed").andExpect(status().isOk()).andExpect(jsonPath("$.reason").value("Changed"));
        refresh(); assertEquals("Changed",request(id).getReason());
    }
    @Test void unchangedUpdateSucceeds() throws Exception { Long id=create(); update(id,"Test").andExpect(status().isOk()); }
    @Test void updatesDates() throws Exception {
        Long id=create(); start=start.plusDays(2); update(id,"Test").andExpect(status().isOk());
        refresh(); assertEquals(start,request(id).getStartDateTime());
    }
    @Test void rejectsApprovedUpdate() throws Exception { Long id=create(); approve(id); update(id,"Changed").andExpect(status().isConflict()); }
    @Test void rejectsRejectedUpdate() throws Exception { Long id=create(); reject(id).andExpect(status().isOk()); update(id,"Changed").andExpect(status().isConflict()); }
    @Test void rejectsCancelledUpdate() throws Exception { Long id=create(); cancel(id); update(id,"Changed").andExpect(status().isConflict()); }
    @Test void rejectsUpdateOverlap() throws Exception {
        Long id=create(); start=start.plusDays(1); create(); update(id,"Changed").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("OVERLAPPING_LEAVE_REQUEST"));
    }
    // CANCEL: 5 cases
    @Test void cancelsPending() throws Exception {
        Long id=create(); cancel(id); refresh(); assertEquals(LeaveRequestStatus.CANCELLED,request(id).getStatus()); assertNotNull(request(id).getCancelledAt()); assertNull(request(id).getApprovedLeave());
    }
    @Test void rejectsSecondCancel() throws Exception { Long id=create(); cancel(id); action(EMP+"/"+id+"/cancel",account).andExpect(status().isConflict()); }
    @Test void rejectsApprovedCancel() throws Exception { Long id=create(); approve(id); action(EMP+"/"+id+"/cancel",account).andExpect(status().isConflict()); }
    @Test void rejectsRejectedCancel() throws Exception { Long id=create(); reject(id).andExpect(status().isOk()); action(EMP+"/"+id+"/cancel",account).andExpect(status().isConflict()); }
    @Test void rejectsMissingCancel() throws Exception { action(EMP+"/"+Long.MAX_VALUE+"/cancel",account).andExpect(status().isNotFound()); }
}
