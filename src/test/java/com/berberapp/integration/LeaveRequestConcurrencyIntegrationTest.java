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
import java.util.concurrent.*;
import java.time.LocalTime;
import org.junit.jupiter.api.AfterEach;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import com.berberapp.entity.EmployeeWorkingHours;
import com.berberapp.entity.EmployeeServiceAssignment;
import com.berberapp.repository.EmployeeWorkingHoursRepository;
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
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
class LeaveRequestConcurrencyIntegrationTest extends BaseIntegrationTest {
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
    @Autowired private JdbcTemplate jdbc;
    @Autowired private TransactionTemplate tx;
    @Autowired private BarberServiceRepository barberServiceRepository;
    @Autowired private EmployeeWorkingHoursRepository hoursRepository;
    @Autowired private EmployeeServiceAssignmentRepository assignmentRepository;
    private User customer;
    private BarberService service;
    private User owner, externalOwner, employeeUser;
    private BarberShop shop, secondShop, externalShop;
    private Employee employee, secondEmployee, externalEmployee;

    @BeforeEach
    void setUp() {
        NOW = LocalDateTime.now(ZoneId.of("Europe/Istanbul")).toLocalDate().atTime(10, 0);
        tx.executeWithoutResult(t -> {
        owner = createUser("BARBER_OWNER");
        externalOwner = createUser("BARBER_OWNER");
        shop = createShop(owner, "First shop");
        secondShop = createShop(owner, "Second shop");
        externalShop = createShop(externalOwner, "External shop");
        employeeUser = createUser("EMPLOYEE");
        employee = createEmployee(employeeUser, shop);
        secondEmployee = createEmployee(createUser("EMPLOYEE"), secondShop);
        externalEmployee = createEmployee(createUser("EMPLOYEE"), externalShop);
        });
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
            request.setReviewedBy(owner);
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


    private String token(User user) { return "Bearer " + jwtService.generateToken(user); }
    private MockHttpServletRequestBuilder approve(Long id) {
        return patch(URL + "/" + id + "/approve").header("Authorization", token(owner));
    }
    private MockHttpServletRequestBuilder reject(Long id) {
        return patch(URL + "/" + id + "/reject").header("Authorization", token(owner))
            .contentType(MediaType.APPLICATION_JSON).content("{\"rejectionReason\":\"Test\"}");
    }
    private MockHttpServletRequestBuilder cancel(Long id) {
        return patch("/api/employee/leave-requests/" + id + "/cancel").header("Authorization", token(employeeUser));
    }
    private String body() {
        return "{\"leaveType\":\"ANNUAL_LEAVE\",\"startDateTime\":\"" + NOW.plusDays(3)
            + "\",\"endDateTime\":\"" + NOW.plusDays(3).plusHours(2) + "\"}";
    }
    private MockHttpServletRequestBuilder create() {
        return post("/api/employee/leave-requests").header("Authorization", token(employeeUser))
            .contentType(MediaType.APPLICATION_JSON).content(body());
    }
    private Long pending(Employee e) {
        return tx.execute(t -> createLeaveRequest(e, LeaveRequestStatus.PENDING, 3).getId());
    }
    private int[] race(MockHttpServletRequestBuilder a, MockHttpServletRequestBuilder b) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2), start = new CountDownLatch(1);
        try {
            Future<Integer> first = pool.submit(() -> invoke(a, ready, start));
            Future<Integer> second = pool.submit(() -> invoke(b, ready, start));
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            return new int[]{first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS)};
        } finally {
            start.countDown(); pool.shutdownNow();
            assertTrue(pool.awaitTermination(35, TimeUnit.SECONDS));
        }
    }
    private int invoke(MockHttpServletRequestBuilder b, CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Start timeout");
        return mockMvc.perform(b).andReturn().getResponse().getStatus();
    }
    private void oneWinner(int[] result, int success) {
        assertTrue((result[0] == success && result[1] == 409) || (result[1] == success && result[0] == 409), java.util.Arrays.toString(result));
    }
    private long leaves(Employee e) { return leaveRepository.findByEmployeeId(e.getId()).size(); }
    private void terminal(Long id, LeaveRequestStatus expected) {
        tx.executeWithoutResult(t -> {
            var r = leaveRequestRepository.findById(id).orElseThrow();
            assertEquals(expected, r.getStatus());
            assertEquals(expected == LeaveRequestStatus.APPROVED, r.getApprovedLeave() != null);
        });
    }
    @Test void doubleApproval() throws Exception { Long id=pending(employee); oneWinner(race(approve(id),approve(id)),200); terminal(id,LeaveRequestStatus.APPROVED); assertEquals(1,leaves(employee)); }
    @Test void approveReject() throws Exception { Long id=pending(employee); int[] r=race(approve(id),reject(id)); oneWinner(r,200); terminal(id,r[0]==200?LeaveRequestStatus.APPROVED:LeaveRequestStatus.REJECTED); assertEquals(r[0]==200?1:0,leaves(employee)); }
    @Test void approveCancel() throws Exception { Long id=pending(employee); int[] r=race(approve(id),cancel(id)); oneWinner(r,200); terminal(id,r[0]==200?LeaveRequestStatus.APPROVED:LeaveRequestStatus.CANCELLED); assertEquals(r[0]==200?1:0,leaves(employee)); }
    @Test void doubleReject() throws Exception { Long id=pending(employee); oneWinner(race(reject(id),reject(id)),200); terminal(id,LeaveRequestStatus.REJECTED); assertEquals(0,leaves(employee)); }
    @Test void rejectCancel() throws Exception { Long id=pending(employee); int[] r=race(reject(id),cancel(id)); oneWinner(r,200); terminal(id,r[0]==200?LeaveRequestStatus.REJECTED:LeaveRequestStatus.CANCELLED); assertEquals(0,leaves(employee)); }
    @Test void doubleCancel() throws Exception { Long id=pending(employee); oneWinner(race(cancel(id),cancel(id)),200); terminal(id,LeaveRequestStatus.CANCELLED); assertEquals(0,leaves(employee)); }
    @Test void overlappingRequests() throws Exception { oneWinner(race(create(),create()),201); assertEquals(1,leaveRequestRepository.countByEmployeeIdAndStatus(employee.getId(),LeaveRequestStatus.PENDING)); assertEquals(0,leaves(employee)); }
    @Test void approveAndDirectLeave() throws Exception {
        Long id=pending(employee);
        int[] r=race(approve(id),post("/api/owner/employees/"+employee.getId()+"/leaves").header("Authorization",token(owner)).contentType(MediaType.APPLICATION_JSON).content(body()));
        assertTrue((r[0]==200 && r[1]==409)||(r[0]==409 && r[1]==201),java.util.Arrays.toString(r));
        terminal(id,r[0]==200?LeaveRequestStatus.APPROVED:LeaveRequestStatus.PENDING); assertEquals(1,leaves(employee));
    }
    @Test void independentApprovals() throws Exception { Long a=pending(employee),b=pending(secondEmployee); assertArrayEquals(new int[]{200,200},race(approve(a),approve(b))); terminal(a,LeaveRequestStatus.APPROVED); terminal(b,LeaveRequestStatus.APPROVED); assertEquals(1,leaves(employee)); assertEquals(1,leaves(secondEmployee)); }
    @Test void approveAndBooking() throws Exception {
        Long id=pending(employee);
        tx.executeWithoutResult(t -> {
            customer=createUser("CUSTOMER");
            service=new BarberService(); service.setName("Test"); service.setPrice(new BigDecimal("350.00")); service.setDurationMinutes(30); service.setActive(true); service.setBarberShop(shop); service=barberServiceRepository.saveAndFlush(service);
            EmployeeServiceAssignment a=new EmployeeServiceAssignment(); a.setEmployee(employee); a.setService(service); assignmentRepository.saveAndFlush(a);
            EmployeeWorkingHours h=new EmployeeWorkingHours(); h.setEmployee(employee); h.setDayOfWeek(NOW.plusDays(3).getDayOfWeek()); h.setStartTime(LocalTime.of(9,0)); h.setEndTime(LocalTime.of(17,0)); h.setWorkingDay(true); hoursRepository.saveAndFlush(h);
        });
        String json="{\"employeeId\":"+employee.getId()+",\"serviceId\":"+service.getId()+",\"startDateTime\":\""+NOW.plusDays(3)+"\"}";
        int[] r=race(approve(id),post("/api/customer/appointments").header("Authorization",token(customer)).contentType(MediaType.APPLICATION_JSON).content(json));
        assertTrue((r[0]==200 && (r[1]==409 || r[1]==400))||(r[0]==409 && r[1]==201),java.util.Arrays.toString(r));
        terminal(id,r[0]==200?LeaveRequestStatus.APPROVED:LeaveRequestStatus.PENDING);
        assertEquals(r[0]==200?1:0,leaves(employee));
        assertEquals(r[1]==201?1:0,jdbc.queryForObject("select count(*) from appointments where employee_id=?",Long.class,employee.getId()));
    }
    @AfterEach void cleanup() {
        if(owner==null) return;
        tx.executeWithoutResult(t -> {
            for(Employee e:new Employee[]{employee,secondEmployee,externalEmployee}) {
                if(e==null) continue;
                Long id=e.getId();
                Long uid=jdbc.queryForObject("select user_id from employees where id=?",Long.class,id);
                jdbc.update("delete from notifications where recipient_id=?",uid);
                jdbc.update("delete from appointments where employee_id=?",id);
                jdbc.update("delete from employee_leave_requests where employee_id=?",id);
                jdbc.update("delete from employee_leaves where employee_id=?",id);
                jdbc.update("delete from employee_service_assignments where employee_id=?",id);
                jdbc.update("delete from employee_working_hours where employee_id=?",id);
                jdbc.update("delete from employees where id=?",id);
                jdbc.update("delete from users where id=?",uid);
            }
            for(BarberShop sh:new BarberShop[]{shop,secondShop,externalShop}) if(sh!=null) {
                jdbc.update("delete from barber_services where barber_shop_id=?",sh.getId());
                jdbc.update("delete from barber_shops where id=?",sh.getId());
            }
            for(User u:new User[]{owner,externalOwner,customer}) if(u!=null) {
                jdbc.update("delete from notifications where recipient_id=?",u.getId());
                jdbc.update("delete from users where id=?",u.getId());
            }
        });
    }
}
