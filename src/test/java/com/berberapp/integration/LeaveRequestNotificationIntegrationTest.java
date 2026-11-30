package com.berberapp.integration;

import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.*;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.*;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import com.berberapp.entity.*;
import com.berberapp.enums.*;
import com.berberapp.repository.*;
import com.berberapp.security.JwtService;
import com.berberapp.service.*;

@AutoConfigureMockMvc
@Transactional
class LeaveRequestNotificationIntegrationTest extends BaseIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private BarberShopRepository barberShopRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private EmployeeLeaveRequestRepository requestRepository;
    @Autowired private EmployeeLeaveRepository leaveRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private NotificationService notificationService;
    @Autowired private LeaveRequestNotificationService eventService;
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
    private long count(User recipient, NotificationType type) {
        refresh();
        return notificationRepository.findByRecipientIdAndDeletedFalseOrderByCreatedAtDescIdDesc(
                recipient.getId(), PageRequest.of(0, 100)).getContent().stream()
                .filter(n -> n.getType() == type).count();
    }
    private void expect(User recipient, NotificationType type, long expected) {
        assertEquals(expected, count(recipient, type));
    }

    @Test
    void createdNotifiesOwner() throws Exception {
        create();
        expect(owner, NotificationType.LEAVE_REQUEST_CREATED, 1);
    }

    @Test
    void createdDoesNotNotifyEmployee() throws Exception {
        create();
        expect(account, NotificationType.LEAVE_REQUEST_CREATED, 0);
    }

    @Test
    void overlappingCreationDoesNotNotify() throws Exception {
        create();
        createAction("Other").andExpect(status().isConflict());
        expect(owner, NotificationType.LEAVE_REQUEST_CREATED, 1);
    }

    @Test
    void changedRequestNotifiesOwner() throws Exception {
        Long id = create();
        update(id, "Changed").andExpect(status().isOk());
        expect(owner, NotificationType.LEAVE_REQUEST_UPDATED, 1);
    }

    @Test
    void unchangedRequestDoesNotNotify() throws Exception {
        Long id = create();
        update(id, "Test").andExpect(status().isOk());
        expect(owner, NotificationType.LEAVE_REQUEST_UPDATED, 0);
    }

    @Test
    void multipleUpdatesNotifySeparately() throws Exception {
        Long id = create();
        update(id, "First").andExpect(status().isOk());
        update(id, "Second").andExpect(status().isOk());
        expect(owner, NotificationType.LEAVE_REQUEST_UPDATED, 2);
    }

    @Test
    void cancelNotifiesOwner() throws Exception {
        Long id = create();
        action(EMP + "/" + id + "/cancel", account).andExpect(status().isOk());
        expect(owner, NotificationType.LEAVE_REQUEST_CANCELLED, 1);
    }

    @Test
    void secondCancelDoesNotNotify() throws Exception {
        Long id = create();
        action(EMP + "/" + id + "/cancel", account).andExpect(status().isOk());
        action(EMP + "/" + id + "/cancel", account).andExpect(status().isConflict());
        expect(owner, NotificationType.LEAVE_REQUEST_CANCELLED, 1);
    }

    @Test
    void approvalNotifiesEmployee() throws Exception {
        Long id = create();
        action(OWN + "/" + id + "/approve", owner).andExpect(status().isOk());
        expect(account, NotificationType.LEAVE_REQUEST_APPROVED, 1);
        assertNotNull(request(id).getApprovedLeave());
    }

    @Test
    void approvalDoesNotDuplicateDirectLeaveNotification() throws Exception {
        Long id = create();
        action(OWN + "/" + id + "/approve", owner).andExpect(status().isOk());
        expect(account, NotificationType.EMPLOYEE_LEAVE_CREATED, 0);
    }

    @Test
    void secondApprovalDoesNotNotify() throws Exception {
        Long id = create();
        action(OWN + "/" + id + "/approve", owner).andExpect(status().isOk());
        action(OWN + "/" + id + "/approve", owner).andExpect(status().isConflict());
        expect(account, NotificationType.LEAVE_REQUEST_APPROVED, 1);
    }

    @Test
    void rejectionNotifiesEmployee() throws Exception {
        Long id = create();
        reject(id).andExpect(status().isOk());
        expect(account, NotificationType.LEAVE_REQUEST_REJECTED, 1);
        assertNull(request(id).getApprovedLeave());
    }

    @Test
    void secondRejectionDoesNotNotify() throws Exception {
        Long id = create();
        reject(id).andExpect(status().isOk());
        reject(id).andExpect(status().isConflict());
        expect(account, NotificationType.LEAVE_REQUEST_REJECTED, 1);
    }

    @Test
    void deduplicatesCreated() throws Exception {
        Long id = create();
        assertFalse(eventService.notifyRequestCreated(request(id)));
        expect(owner, NotificationType.LEAVE_REQUEST_CREATED, 1);
    }

    @Test
    void deduplicatesApproved() throws Exception {
        Long id = create();
        action(OWN + "/" + id + "/approve", owner).andExpect(status().isOk());
        assertFalse(eventService.notifyRequestApproved(request(id)));
        expect(account, NotificationType.LEAVE_REQUEST_APPROVED, 1);
    }

    @Test
    void deduplicatesRejected() throws Exception {
        Long id = create();
        reject(id).andExpect(status().isOk());
        assertFalse(eventService.notifyRequestRejected(request(id)));
        expect(account, NotificationType.LEAVE_REQUEST_REJECTED, 1);
    }

    @Test
    void rollbackCreation() throws Exception {
        Long id = create();
        Long recipientId = owner.getId();
        assertTrue(notificationRepository.countByRecipientIdAndDeletedFalseAndReadFalse(recipientId) > 0);
        TestTransaction.flagForRollback();
        TestTransaction.end();
        TestTransaction.start();
        assertFalse(requestRepository.existsById(id));
        assertEquals(0L, notificationRepository.countByRecipientIdAndDeletedFalseAndReadFalse(recipientId));
    }

    @Test
    void rollbackApproval() throws Exception {
        Long id = create();
        action(OWN + "/" + id + "/approve", owner).andExpect(status().isOk());
        Long leaveId = request(id).getApprovedLeave().getId();
        Long recipientId = account.getId();
        assertTrue(notificationRepository.countByRecipientIdAndDeletedFalseAndReadFalse(recipientId) > 0);
        TestTransaction.flagForRollback();
        TestTransaction.end();
        TestTransaction.start();
        assertFalse(requestRepository.existsById(id));
        assertFalse(leaveRepository.existsById(leaveId));
        assertEquals(0L, notificationRepository.countByRecipientIdAndDeletedFalseAndReadFalse(recipientId));
    }

    @Test
    void inactiveOwnerReceivesNoNotification() throws Exception {
        owner.setActive(false);
        userRepository.saveAndFlush(owner);
        create();
        expect(owner, NotificationType.LEAVE_REQUEST_CREATED, 0);
    }

    @Test
    void inactiveEmployeeAccountReceivesNoApproval() throws Exception {
        Long id = create();
        account.setActive(false);
        userRepository.saveAndFlush(account);
        action(OWN + "/" + id + "/approve", owner).andExpect(status().isOk());
        expect(account, NotificationType.LEAVE_REQUEST_APPROVED, 0);
    }

    @Test
    void foreignOwnerCannotApprove() throws Exception {
        Long id = create();
        User foreign = user("Foreign", "BARBER_OWNER");
        action(OWN + "/" + id + "/approve", foreign).andExpect(status().isNotFound());
        expect(account, NotificationType.LEAVE_REQUEST_APPROVED, 0);
    }

    @Test
    void foreignOwnerReceivesNoCreationNotification() throws Exception {
        User foreign = user("Foreign", "BARBER_OWNER");
        create();
        expect(foreign, NotificationType.LEAVE_REQUEST_CREATED, 0);
    }

    @Test
    void createdReferenceMatchesRequest() throws Exception {
        Long id = create();
        refresh();
        var rows = notificationRepository.findByRecipientIdAndDeletedFalseOrderByCreatedAtDescIdDesc(owner.getId(), PageRequest.of(0, 100)).getContent();
        var n = rows.stream().filter(x -> x.getType() == NotificationType.LEAVE_REQUEST_CREATED).findFirst().orElseThrow();
        assertEquals(NotificationReferenceType.EMPLOYEE_LEAVE_REQUEST, n.getReferenceType());
        assertEquals(id, n.getReferenceId());
    }

    @Test
    void approvedReferenceMatchesRequestNotLeave() throws Exception {
        Long id = create();
        action(OWN + "/" + id + "/approve", owner).andExpect(status().isOk());
        refresh();
        var rows = notificationRepository.findByRecipientIdAndDeletedFalseOrderByCreatedAtDescIdDesc(account.getId(), PageRequest.of(0, 100)).getContent();
        var n = rows.stream().filter(x -> x.getType() == NotificationType.LEAVE_REQUEST_APPROVED).findFirst().orElseThrow();
        assertEquals(NotificationReferenceType.EMPLOYEE_LEAVE_REQUEST, n.getReferenceType());
        assertEquals(id, n.getReferenceId());
    }

    @Test
    void unreadCountIncreases() throws Exception {
        long before = notificationService.getUnreadCount(owner.getEmail()).getUnreadCount();
        create();
        assertEquals(before + 1, notificationService.getUnreadCount(owner.getEmail()).getUnreadCount());
    }
}
