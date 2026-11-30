package com.berberapp.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import jakarta.persistence.EntityManager;
import org.springframework.http.MediaType;
import com.berberapp.enums.AppointmentStatus;
import org.junit.jupiter.params.provider.EnumSource;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import com.berberapp.entity.User;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeLeave;
import com.berberapp.entity.EmployeeLeaveRequest;
import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberService;
import com.berberapp.enums.LeaveType;
import com.berberapp.enums.LeaveRequestStatus;
import com.berberapp.repository.UserRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.EmployeeLeaveRepository;
import com.berberapp.repository.EmployeeLeaveRequestRepository;
import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Transactional
class OwnerLeaveRequestApiIntegrationTest extends BaseIntegrationTest {
    private static final String URL = "/api/owner/leave-requests";
    private LocalDateTime NOW;
    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private BarberShopRepository barberShopRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private EmployeeLeaveRepository leaveRepository;
    @Autowired private EmployeeLeaveRequestRepository leaveRequestRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;
    private User owner, externalOwner, employeeUser;
    private BarberShop shop, secondShop, externalShop;
    private Employee employee, secondEmployee, externalEmployee;

    @BeforeEach
    void setUp() {
        NOW = LocalDateTime.now(ZoneId.of("Europe/Istanbul")).withNano(0);
        owner = createUser("BARBER_OWNER");
        externalOwner = createUser("BARBER_OWNER");
        shop = createShop(owner, "First shop");
        secondShop = createShop(owner, "Second shop");
        externalShop = createShop(externalOwner, "External shop");
        employeeUser = createUser("EMPLOYEE");
        employee = createEmployee(employeeUser, shop);
        secondEmployee = createEmployee(createUser("EMPLOYEE"), secondShop);
        externalEmployee = createEmployee(createUser("EMPLOYEE"), externalShop);
    }

    private User createUser(String role) {
        User user = new User();
        user.setName(role + " Test");
        user.setEmail(
                UUID.randomUUID() + "@test.com");
        user.setPassword(
                passwordEncoder.encode("Test12345"));
        user.setPhone("05551234567");
        user.setRole(role);
        user.setActive(true);
        user.setPasswordChangeRequired(false);
        return userRepository.saveAndFlush(user);
    }
    private BarberShop createShop(
            User shopOwner,
            String name) {
        BarberShop barberShop = new BarberShop();
        barberShop.setName(name);
        barberShop.setCity("Samsun");
        barberShop.setDistrict("Atakum");
        barberShop.setAddress("Test Adres");
        barberShop.setPhone("05551234567");
        barberShop.setDescription("Test Berber");
        barberShop.setOwner(shopOwner);
        return barberShopRepository
                .saveAndFlush(barberShop);
    }
    private Employee createEmployee(
            User user,
            BarberShop barberShop) {
        Employee newEmployee = new Employee();
        newEmployee.setName(user.getName());
        newEmployee.setPhone(user.getPhone());
        newEmployee.setSpecialization("Sac Kesimi");
        newEmployee.setDescription("Test Calisan");
        newEmployee.setActive(true);
        newEmployee.setBarberShop(barberShop);
        newEmployee.setUser(user);
        return employeeRepository
                .saveAndFlush(newEmployee);
    }
    private EmployeeLeave createLeave(
            Employee targetEmployee,
            LocalDateTime start,
            LocalDateTime end) {
        EmployeeLeave leave = new EmployeeLeave();
        leave.setEmployee(targetEmployee);
        leave.setLeaveType(LeaveType.ANNUAL_LEAVE);
        leave.setStartDateTime(start);
        leave.setEndDateTime(end);
        leave.setReason("Test izin");
        return leaveRepository.saveAndFlush(leave);
    }
    private EmployeeLeaveRequest createLeaveRequest(
            Employee target, LeaveRequestStatus state, int dayOffset) {
        EmployeeLeaveRequest request = new EmployeeLeaveRequest();
        LocalDateTime start = NOW.plusDays(dayOffset);
        request.setEmployee(target);
        request.setLeaveType(LeaveType.ANNUAL_LEAVE);
        request.setStartDateTime(start);
        request.setEndDateTime(start.plusHours(2));
        request.setReason("Test izin talebi");
        request.setStatus(state);
        if (state == LeaveRequestStatus.APPROVED || state == LeaveRequestStatus.REJECTED) {
            request.setReviewedBy(target.getBarberShop().getOwner());
            request.setReviewedAt(NOW);
        }
        if (state == LeaveRequestStatus.APPROVED) {
            request.setApprovedLeave(createLeave(target, start, start.plusHours(2)));
        }
        if (state == LeaveRequestStatus.REJECTED) {
            request.setRejectionReason("Test ret");
        }
        if (state == LeaveRequestStatus.CANCELLED) {
            request.setCancelledAt(NOW);
        }
        return leaveRequestRepository.saveAndFlush(request);
    }

    @Autowired private EntityManager entityManager;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private BarberServiceRepository barberServiceRepository;

    private String token() { return "Bearer " + jwtService.generateToken(owner); }
    private ResultActions read(String suffix, String... filters) throws Exception {
        var builder = get(URL + suffix).header("Authorization", token());
        for (int i = 0; i < filters.length; i += 2) builder.param(filters[i], filters[i+1]);
        return mockMvc.perform(builder);
    }
    private ResultActions approve(Long id) throws Exception {
        return mockMvc.perform(patch(URL + "/" + id + "/approve").header("Authorization", token()));
    }
    private ResultActions reject(Long id, String body) throws Exception {
        return mockMvc.perform(patch(URL + "/" + id + "/reject").header("Authorization", token())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
    private EmployeeLeaveRequest pending() { return createLeaveRequest(employee, LeaveRequestStatus.PENDING, 3); }
    private EmployeeLeaveRequest reload(Long id) {
        entityManager.flush(); entityManager.clear();
        return leaveRequestRepository.findById(id).orElseThrow();
    }
    private void appointment(EmployeeLeaveRequest r, AppointmentStatus state) {
        BarberService service = new BarberService();
        service.setName("Test service"); service.setDescription("Test");
        service.setPrice(new BigDecimal("350.00")); service.setDurationMinutes(30);
        service.setActive(true); service.setBarberShop(shop);
        barberServiceRepository.saveAndFlush(service);
        Appointment a = new Appointment();
        a.setCustomer(createUser("CUSTOMER")); a.setBarberShop(shop); a.setEmployee(employee);
        a.setService(service); a.setServiceName(service.getName()); a.setTotalPrice(service.getPrice());
        a.setDurationMinutes(30); a.setStartDateTime(r.getStartDateTime());
        a.setEndDateTime(r.getStartDateTime().plusMinutes(30)); a.setStatus(state);
        appointmentRepository.saveAndFlush(a);
    }

    // LIST: 8
    @Test void emptyList() throws Exception { read("").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0)); }
    @Test void allOwnedShops() throws Exception {
        pending(); createLeaveRequest(secondEmployee, LeaveRequestStatus.PENDING, 4);
        createLeaveRequest(externalEmployee, LeaveRequestStatus.PENDING, 4);
        read("").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
    }
    @Test void shopFilter() throws Exception {
        var r = pending(); createLeaveRequest(secondEmployee, LeaveRequestStatus.PENDING, 4);
        read("", "shopId", shop.getId().toString()).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(r.getId()));
    }
    @Test void employeeFilter() throws Exception {
        var r = pending(); createLeaveRequest(secondEmployee, LeaveRequestStatus.PENDING, 4);
        read("", "employeeId", employee.getId().toString()).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(r.getId()));
    }
    @Test void statusFilter() throws Exception {
        pending(); createLeaveRequest(employee, LeaveRequestStatus.REJECTED, 4);
        read("", "status", "REJECTED").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].status").value("REJECTED"));
    }
    @Test void pendingOnly() throws Exception {
        pending(); createLeaveRequest(employee, LeaveRequestStatus.CANCELLED, 4);
        read("/pending").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].status").value("PENDING"));
    }
    @Test void externalShopFilter() throws Exception { read("", "shopId", externalShop.getId().toString()).andExpect(status().isNotFound()); }
    @Test void mismatchedFilters() throws Exception { read("", "shopId", shop.getId().toString(), "employeeId", secondEmployee.getId().toString()).andExpect(status().isNotFound()); }

    // DETAIL: 3
    @Test void ownDetail() throws Exception { var r = pending(); read("/"+r.getId()).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(r.getId())); }
    @Test void missingDetail() throws Exception { read("/"+Long.MAX_VALUE).andExpect(status().isNotFound()); }
    @Test void externalDetail() throws Exception { var r = createLeaveRequest(externalEmployee, LeaveRequestStatus.PENDING, 3); read("/"+r.getId()).andExpect(status().isNotFound()); }

    // APPROVE: 10
    @Test void approvalCreatesActualLeave() throws Exception {
        var r = pending(); Long id = r.getId();
        approve(id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED")).andExpect(jsonPath("$.approvedLeaveId").isNumber());
        var saved = reload(id); assertEquals(LeaveRequestStatus.APPROVED, saved.getStatus());
        assertNotNull(saved.getReviewedAt()); assertEquals(owner.getId(), saved.getReviewedBy().getId());
        var leave = saved.getApprovedLeave(); assertNotNull(leave);
        assertEquals(saved.getStartDateTime(), leave.getStartDateTime()); assertEquals(saved.getEndDateTime(), leave.getEndDateTime());
        assertEquals(saved.getLeaveType(), leave.getLeaveType()); assertEquals(saved.getReason(), leave.getReason());
        assertEquals(employee.getId(), leave.getEmployee().getId()); assertEquals(1, leaveRepository.findByEmployeeId(employee.getId()).size());
    }
    @ParameterizedTest @EnumSource(value=LeaveRequestStatus.class, names={"APPROVED","REJECTED","CANCELLED"})
    void cannotApproveTerminal(LeaveRequestStatus state) throws Exception {
        var r = createLeaveRequest(employee,state,3); approve(r.getId()).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_LEAVE_REQUEST_TRANSITION"));
    }
    @Test void cannotApproveStarted() throws Exception { var r=createLeaveRequest(employee,LeaveRequestStatus.PENDING,-1); approve(r.getId()).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LEAVE_REQUEST_ALREADY_STARTED")); }
    @Test void cannotApproveInactiveEmployee() throws Exception { var r=pending(); employee.setActive(false); employeeRepository.saveAndFlush(employee); approve(r.getId()).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EMPLOYEE_INACTIVE")); }
    @Test void cannotApproveOverlappingLeave() throws Exception { var r=pending(); createLeave(employee,r.getStartDateTime(),r.getEndDateTime()); approve(r.getId()).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("OVERLAPPING_EMPLOYEE_LEAVE")); }
    @ParameterizedTest @EnumSource(value=AppointmentStatus.class,names={"PENDING","CONFIRMED","IN_PROGRESS"})
    void cannotApproveBlockingAppointment(AppointmentStatus state) throws Exception { var r=pending(); appointment(r,state); approve(r.getId()).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LEAVE_APPOINTMENT_CONFLICT")); }

    // REJECT: 9
    @Test void rejectionPersistsReasonWithoutLeave() throws Exception {
        var r=pending(); Long id=r.getId(); reject(id,"{\"rejectionReason\":\"  Test ret  \"}").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"));
        var saved=reload(id); assertEquals(LeaveRequestStatus.REJECTED,saved.getStatus()); assertEquals("Test ret",saved.getRejectionReason()); assertNotNull(saved.getReviewedAt()); assertEquals(owner.getId(),saved.getReviewedBy().getId()); assertNull(saved.getApprovedLeave()); assertTrue(leaveRepository.findByEmployeeId(employee.getId()).isEmpty());
    }
    @ParameterizedTest @EnumSource(value=LeaveRequestStatus.class,names={"APPROVED","REJECTED","CANCELLED"})
    void cannotRejectTerminal(LeaveRequestStatus state) throws Exception { var r=createLeaveRequest(employee,state,3); reject(r.getId(),"{\"rejectionReason\":\"Test\"}").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_LEAVE_REQUEST_TRANSITION")); }
    @Test void missingReason() throws Exception { reject(pending().getId(),"{}").andExpect(status().isBadRequest()); }
    @Test void blankReason() throws Exception { reject(pending().getId(),"{\"rejectionReason\":\"   \"}").andExpect(status().isBadRequest()); }
    @Test void longReason() throws Exception { reject(pending().getId(),"{\"rejectionReason\":\""+"x".repeat(1001)+"\"}").andExpect(status().isBadRequest()); }
    @Test void canRejectExpiredPending() throws Exception { var r=createLeaveRequest(employee,LeaveRequestStatus.PENDING,-1); reject(r.getId(),"{\"rejectionReason\":\"Test\"}").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED")); }
    @Test void cannotRejectExternalRequest() throws Exception { var r=createLeaveRequest(externalEmployee,LeaveRequestStatus.PENDING,3); reject(r.getId(),"{\"rejectionReason\":\"Test\"}").andExpect(status().isNotFound()); }
}
