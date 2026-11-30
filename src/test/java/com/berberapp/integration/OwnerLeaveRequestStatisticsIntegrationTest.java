package com.berberapp.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import com.berberapp.entity.*;
import com.berberapp.enums.LeaveType;
import com.berberapp.enums.LeaveRequestStatus;
import com.berberapp.repository.*;
import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Transactional
class OwnerLeaveRequestStatisticsIntegrationTest extends BaseIntegrationTest {
    private static final String URL = "/api/owner/leave-requests/statistics";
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

    private ResultActions statistics(User user, Long shopId) throws Exception {
        var request = get(URL).header("Authorization", "Bearer " + jwtService.generateToken(user));
        if (shopId != null) request.param("shopId", shopId.toString());
        return mockMvc.perform(request);
    }

    private void assertStatistics(ResultActions result, int pending, int approved,
            int rejected, int cancelled) throws Exception {
        result.andExpect(status().isOk())
            .andExpect(jsonPath("$.pendingRequests").value(pending))
            .andExpect(jsonPath("$.approvedRequests").value(approved))
            .andExpect(jsonPath("$.rejectedRequests").value(rejected))
            .andExpect(jsonPath("$.cancelledRequests").value(cancelled))
            .andExpect(jsonPath("$.totalRequests").value(pending + approved + rejected + cancelled));
    }

    @Test
    void shouldReturnZeroWithoutRequests() throws Exception {
        assertStatistics(statistics(owner, null), 0, 0, 0, 0);
    }

    @Test
    void shouldAggregateAllOwnedShops() throws Exception {
        createLeaveRequest(employee, LeaveRequestStatus.PENDING, 3);
        createLeaveRequest(secondEmployee, LeaveRequestStatus.PENDING, 4);
        createLeaveRequest(employee, LeaveRequestStatus.APPROVED, 5);
        createLeaveRequest(secondEmployee, LeaveRequestStatus.REJECTED, 6);
        createLeaveRequest(employee, LeaveRequestStatus.CANCELLED, 7);
        createLeaveRequest(externalEmployee, LeaveRequestStatus.PENDING, 8);
        assertStatistics(statistics(owner, null), 2, 1, 1, 1);
    }

    @Test
    void shouldFilterByOwnedShop() throws Exception {
        createLeaveRequest(employee, LeaveRequestStatus.PENDING, 3);
        createLeaveRequest(secondEmployee, LeaveRequestStatus.APPROVED, 4);
        assertStatistics(statistics(owner, shop.getId()), 1, 0, 0, 0);
        assertStatistics(statistics(owner, secondShop.getId()), 0, 1, 0, 0);
    }

    @Test
    void shouldIsolateOwners() throws Exception {
        createLeaveRequest(employee, LeaveRequestStatus.PENDING, 3);
        createLeaveRequest(externalEmployee, LeaveRequestStatus.REJECTED, 4);
        assertStatistics(statistics(owner, null), 1, 0, 0, 0);
        assertStatistics(statistics(externalOwner, null), 0, 0, 1, 0);
    }

    @Test
    void shouldReturnZeroForEmptyOwnedShop() throws Exception {
        createLeaveRequest(secondEmployee, LeaveRequestStatus.PENDING, 3);
        assertStatistics(statistics(owner, shop.getId()), 0, 0, 0, 0);
    }

    @Test
    void shouldExcludeDirectLeaves() throws Exception {
        createLeave(employee, NOW.plusDays(3), NOW.plusDays(4));
        assertStatistics(statistics(owner, null), 0, 0, 0, 0);
    }

    @Test
    void shouldIncludeHistoricalRequests() throws Exception {
        createLeaveRequest(employee, LeaveRequestStatus.CANCELLED, -30);
        assertStatistics(statistics(owner, null), 0, 0, 0, 1);
    }

    @Test
    void shouldRejectExternalShop() throws Exception {
        statistics(owner, externalShop.getId()).andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("SHOP_NOT_FOUND"));
    }

    @Test
    void shouldRejectUnknownShop() throws Exception {
        statistics(owner, Long.MAX_VALUE).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void shouldRejectInvalidShopId(long id) throws Exception {
        statistics(owner, id).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INVALID_SHOP_ID"));
    }

    @Test
    void shouldRejectMalformedShopId() throws Exception {
        mockMvc.perform(get(URL).param("shopId", "abc")
            .header("Authorization", "Bearer " + jwtService.generateToken(owner)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectMissingToken() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectInvalidToken() throws Exception {
        mockMvc.perform(get(URL).header("Authorization", "Bearer invalid-token"))
            .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {"CUSTOMER", "ADMIN", "EMPLOYEE"})
    void shouldRejectOtherRoles(String role) throws Exception {
        User user = role.equals("EMPLOYEE") ? employeeUser : createUser(role);
        statistics(user, null).andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectInactiveOwner() throws Exception {
        String token = jwtService.generateToken(owner);
        owner.setActive(false);
        userRepository.saveAndFlush(owner);
        mockMvc.perform(get(URL).header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectRevokedToken() throws Exception {
        String token = jwtService.generateToken(owner);
        owner.incrementTokenVersion();
        userRepository.saveAndFlush(owner);
        mockMvc.perform(get(URL).header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized());
    }
}
