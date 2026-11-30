package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.User;
import com.berberapp.entity.Employee;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Notification;

import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.NotificationRepository;

import com.berberapp.security.JwtService;
import com.berberapp.service.NotificationService;

import jakarta.persistence.EntityManager;

@AutoConfigureMockMvc
@Transactional
class EmployeeNotificationSecurityIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private BarberShopRepository barberShopRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private EntityManager entityManager;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String BASE_URL =
            "/api/notifications";

    private static final String PASSWORD =
            "GucluSifre123!";

    private static final String TITLE =
            "Randevu onaylandi";

    private static final String MESSAGE =
            "Randevu basariyla onaylandi.";

    // ==========================================
    // TEST DATA
    // ==========================================

    private User owner;

    private User otherOwner;

    private User customer;

    private BarberShop shop;

    private BarberShop otherShop;

    private Employee employee;

    private Employee otherEmployee;

    private Employee externalEmployee;

    private User employeeAccount;

    private User otherEmployeeAccount;

    private User externalEmployeeAccount;

    private String employeeToken;

    private String ownerToken;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        owner = createUser("BARBER_OWNER");

        otherOwner = createUser("BARBER_OWNER");

        customer = createUser("CUSTOMER");

        shop = createShop(owner);

        otherShop = createShop(otherOwner);

        employee = createEmployee(shop);

        otherEmployee = createEmployee(shop);

        externalEmployee = createEmployee(otherShop);

        employeeAccount =
                createLinkedAccount(employee);

        otherEmployeeAccount =
                createLinkedAccount(otherEmployee);

        externalEmployeeAccount =
                createLinkedAccount(externalEmployee);

        employeeToken =
                bearer(jwtService.generateToken(
                        employeeAccount));

        ownerToken =
                bearer(jwtService.generateToken(owner));
    }

    // ==========================================
    // HELPER: BEARER TOKEN
    // ==========================================

    private String bearer(String token) {

        return "Bearer " + token;
    }

    // ==========================================
    // HELPER: CREATE USER
    // ==========================================

    private User createUser(String role) {

        User user = new User();

        user.setName("Test Kullanici");

        user.setEmail(
                UUID.randomUUID() + "@example.com");

        user.setPassword(
                passwordEncoder.encode(PASSWORD));

        user.setPhone("05551234567");

        user.setRole(role);

        user.setActive(true);

        user.setPasswordChangeRequired(false);

        return userRepository.saveAndFlush(user);
    }

    // ==========================================
    // HELPER: CREATE SHOP
    // ==========================================

    private BarberShop createShop(User shopOwner) {

        BarberShop barberShop = new BarberShop();

        barberShop.setName("Test Barber Shop");

        barberShop.setCity("Samsun");

        barberShop.setDistrict("Atakum");

        barberShop.setAddress("Test Mahallesi No 10");

        barberShop.setPhone("05551234567");

        barberShop.setDescription("Test isletmesi");

        barberShop.setOwner(shopOwner);

        return barberShopRepository
                .saveAndFlush(barberShop);
    }

    // ==========================================
    // HELPER: CREATE EMPLOYEE
    // ==========================================

    private Employee createEmployee(
            BarberShop barberShop) {

        Employee newEmployee = new Employee();

        newEmployee.setName("Test Calisan");

        newEmployee.setPhone("05559876543");

        newEmployee.setSpecialization("Sac Kesimi");

        newEmployee.setDescription("Test calisan");

        newEmployee.setActive(true);

        newEmployee.setBarberShop(barberShop);

        return employeeRepository
                .saveAndFlush(newEmployee);
    }

    // ==========================================
    // HELPER: CREATE LINKED ACCOUNT
    // ==========================================

    private User createLinkedAccount(
            Employee targetEmployee) {

        User account = createUser("EMPLOYEE");

        account.setName(targetEmployee.getName());

        account.setPhone(targetEmployee.getPhone());

        account.setPasswordChangeRequired(false);

        account = userRepository.saveAndFlush(account);

        targetEmployee.setUser(account);

        employeeRepository.saveAndFlush(targetEmployee);

        return account;
    }

    // ==========================================
    // HELPER: CREATE NOTIFICATION
    // ==========================================

    private Long createNotification(
            User recipient,
            Long referenceId) {

        boolean created =
                notificationService.createNotification(

                        recipient.getId(),

                        NotificationType
                                .APPOINTMENT_CONFIRMED,

                        TITLE,

                        MESSAGE,

                        NotificationReferenceType
                                .APPOINTMENT,

                        referenceId);

        assertTrue(created);

        String key =
                "APPOINTMENT:"
                + referenceId
                + ":APPOINTMENT_CONFIRMED:USER:"
                + recipient.getId();

        return notificationRepository
                .findByDeduplicationKey(key)
                .orElseThrow()
                .getId();
    }

    // ==========================================
    // HELPER: RELOAD NOTIFICATION
    // ==========================================

    private Notification reloadNotification(Long id) {

        entityManager.flush();

        entityManager.clear();

        return notificationRepository
                .findById(id)
                .orElseThrow();
    }

    // ==========================================
    // HELPER: RELOAD ACCOUNT
    // ==========================================

    private User reloadAccount(Long userId) {

        entityManager.flush();

        entityManager.clear();

        return userRepository
                .findById(userId)
                .orElseThrow();
    }

    // ==========================================
    // HELPER: NOTIFICATIONS REQUEST
    // ==========================================

    private ResultActions notificationsRequest(
            String token) throws Exception {

        return mockMvc.perform(

                get(BASE_URL)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            token));
    }

    // ==========================================
    // HELPER: ACCOUNT STATUS
    // ==========================================

    private ResultActions changeAccountStatus(
            String action) throws Exception {

        return mockMvc.perform(

                patch("/api/owner/employees/"
                        + employee.getId()
                        + "/account/"
                        + action)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken));
    }

    // ==========================================
    // HELPER: EMPLOYEE STATUS
    // ==========================================

    private ResultActions changeEmployeeStatus(
            String action) throws Exception {

        return mockMvc.perform(

                patch("/api/owner/employees/"
                        + employee.getId()
                        + "/"
                        + action)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken));
    }

    // ==========================================
    // HELPER: ASSERT UNAUTHORIZED
    // ==========================================

    private void assertUnauthorized(
            String token) throws Exception {

        notificationsRequest(token)

                .andExpect(status().isUnauthorized())

                .andExpect(
                        jsonPath("$.code")
                            .value("UNAUTHORIZED"));
    }

    // ==========================================
    // HELPER: ASSERT NOT FOUND
    // ==========================================

    private void assertNotificationNotFound(
            ResultActions result) throws Exception {

        result.andExpect(status().isNotFound())

                .andExpect(
                        jsonPath("$.code")
                            .value("NOTIFICATION_NOT_FOUND"));
    }

    // ==========================================
    // TEST 01: OWN NOTIFICATIONS
    // ==========================================

    @Test
    void test01_shouldListOnlyOwnNotifications()
            throws Exception {

        Long ownId =
                createNotification(employeeAccount, 101L);

        createNotification(otherEmployeeAccount, 102L);

        createNotification(externalEmployeeAccount, 103L);

        createNotification(customer, 104L);

        createNotification(owner, 105L);

        notificationsRequest(employeeToken)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.totalElements")
                            .value(1))

                .andExpect(
                        jsonPath("$.content.length()")
                            .value(1))

                .andExpect(
                        jsonPath("$.content[0].id")
                            .value(ownId.intValue()));
    }

    // ==========================================
    // TEST 02: OWN UNREAD NOTIFICATIONS
    // ==========================================

    @Test
    void test02_shouldListOnlyOwnUnreadNotifications()
            throws Exception {

        Long readId =
                createNotification(employeeAccount, 101L);

        Long unreadId =
                createNotification(employeeAccount, 102L);

        createNotification(otherEmployeeAccount, 103L);

        notificationService.markAsRead(
                readId,
                employeeAccount.getEmail());

        mockMvc.perform(

                get(BASE_URL + "/unread")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.totalElements")
                            .value(1))

                .andExpect(
                        jsonPath("$.content[0].id")
                            .value(unreadId.intValue()))

                .andExpect(
                        jsonPath("$.content[0].read")
                            .value(false));
    }

    // ==========================================
    // TEST 03: OWN UNREAD COUNT
    // ==========================================

    @Test
    void test03_shouldReturnOnlyOwnUnreadCount()
            throws Exception {

        Long readId =
                createNotification(employeeAccount, 101L);

        createNotification(employeeAccount, 102L);

        createNotification(employeeAccount, 103L);

        createNotification(otherEmployeeAccount, 104L);

        createNotification(externalEmployeeAccount, 105L);

        notificationService.markAsRead(
                readId,
                employeeAccount.getEmail());

        mockMvc.perform(

                get(BASE_URL + "/unread-count")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.unreadCount")
                            .value(2));
    }

    // ==========================================
    // TEST 04: OWN NOTIFICATION DETAIL
    // ==========================================

    @Test
    void test04_shouldReturnOwnNotificationDetail()
            throws Exception {

        Long id =
                createNotification(employeeAccount, 101L);

        mockMvc.perform(

                get(BASE_URL + "/{id}", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.id")
                            .value(id.intValue()))

                .andExpect(
                        jsonPath("$.title")
                            .value(TITLE))

                .andExpect(
                        jsonPath("$.message")
                            .value(MESSAGE))

                .andExpect(
                        jsonPath("$.type")
                            .value("APPOINTMENT_CONFIRMED"))

                .andExpect(
                        jsonPath("$.recipientId")
                            .doesNotHaveJsonPath())

                .andExpect(
                        jsonPath("$.deduplicationKey")
                            .doesNotHaveJsonPath())

                .andExpect(
                        jsonPath("$.password")
                            .doesNotHaveJsonPath());
    }

    // ==========================================
    // TEST 05: MARK OWN NOTIFICATION AS READ
    // ==========================================

    @Test
    void test05_shouldMarkOwnNotificationAsRead()
            throws Exception {

        Long id =
                createNotification(employeeAccount, 101L);

        mockMvc.perform(

                patch(BASE_URL + "/{id}/read", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.read").value(true))

                .andExpect(
                        jsonPath("$.readAt").isNotEmpty());

        Notification saved =
                reloadNotification(id);

        assertTrue(saved.isRead());

        assertNotNull(saved.getReadAt());
    }

    // ==========================================
    // TEST 06: MARK ALL OWN NOTIFICATIONS AS READ
    // ==========================================

    @Test
    void test06_shouldMarkOnlyOwnNotificationsAsRead()
            throws Exception {

        Long ownId1 =
                createNotification(employeeAccount, 101L);

        Long ownId2 =
                createNotification(employeeAccount, 102L);

        Long otherId =
                createNotification(otherEmployeeAccount, 103L);

        Long externalId =
                createNotification(externalEmployeeAccount, 104L);

        mockMvc.perform(

                patch(BASE_URL + "/read-all")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.updatedCount")
                            .value(2));

        assertTrue(
                reloadNotification(ownId1).isRead());

        assertTrue(
                reloadNotification(ownId2).isRead());

        assertFalse(
                reloadNotification(otherId).isRead());

        assertFalse(
                reloadNotification(externalId).isRead());
    }

    // ==========================================
    // TEST 07: DELETE OWN NOTIFICATION
    // ==========================================

    @Test
    void test07_shouldSoftDeleteOwnNotification()
            throws Exception {

        Long id =
                createNotification(employeeAccount, 101L);

        mockMvc.perform(

                delete(BASE_URL + "/{id}", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isNoContent());

        Notification saved =
                reloadNotification(id);

        assertTrue(saved.isDeleted());

        assertNotNull(saved.getDeletedAt());

        assertTrue(
                notificationRepository.existsById(id));

        notificationsRequest(employeeToken)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.totalElements")
                            .value(0));
    }

    // ==========================================
    // TEST 08: OTHER EMPLOYEE DETAIL
    // ==========================================

    @Test
    void test08_shouldRejectOtherEmployeesNotificationDetail()
            throws Exception {

        Long id =
                createNotification(
                        otherEmployeeAccount,
                        101L);

        assertNotificationNotFound(

                mockMvc.perform(

                    get(BASE_URL + "/{id}", id)

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                employeeToken)));
    }

    // ==========================================
    // TEST 09: READ OTHER EMPLOYEE NOTIFICATION
    // ==========================================

    @Test
    void test09_shouldRejectReadingOtherEmployeesNotification()
            throws Exception {

        Long id =
                createNotification(
                        otherEmployeeAccount,
                        101L);

        assertNotificationNotFound(

                mockMvc.perform(

                    patch(BASE_URL + "/{id}/read", id)

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                employeeToken)));

        Notification saved =
                reloadNotification(id);

        assertFalse(saved.isRead());

        assertNull(saved.getReadAt());
    }

    // ==========================================
    // TEST 10: DELETE OTHER EMPLOYEE NOTIFICATION
    // ==========================================

    @Test
    void test10_shouldRejectDeletingOtherEmployeesNotification()
            throws Exception {

        Long id =
                createNotification(
                        otherEmployeeAccount,
                        101L);

        assertNotificationNotFound(

                mockMvc.perform(

                    delete(BASE_URL + "/{id}", id)

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                employeeToken)));

        Notification saved =
                reloadNotification(id);

        assertFalse(saved.isDeleted());

        assertNull(saved.getDeletedAt());
    }

    // ==========================================
    // TEST 11: CUSTOMER NOTIFICATION ISOLATION
    // ==========================================

    @Test
    void test11_shouldRejectAccessToCustomerNotification()
            throws Exception {

        Long id =
                createNotification(customer, 101L);

        assertNotificationNotFound(

                mockMvc.perform(

                    get(BASE_URL + "/{id}", id)

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                employeeToken)));

        assertNotificationNotFound(

                mockMvc.perform(

                    patch(BASE_URL + "/{id}/read", id)

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                employeeToken)));

        assertNotificationNotFound(

                mockMvc.perform(

                    delete(BASE_URL + "/{id}", id)

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                employeeToken)));

        Notification saved =
                reloadNotification(id);

        assertFalse(saved.isRead());

        assertFalse(saved.isDeleted());
    }

    // ==========================================
    // TEST 12: OWNER NOTIFICATION ISOLATION
    // ==========================================

    @Test
    void test12_shouldRejectAccessToOwnerNotification()
            throws Exception {

        Long id =
                createNotification(owner, 101L);

        assertNotificationNotFound(

                mockMvc.perform(

                    get(BASE_URL + "/{id}", id)

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                employeeToken)));

        assertNotificationNotFound(

                mockMvc.perform(

                    patch(BASE_URL + "/{id}/read", id)

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                employeeToken)));

        assertNotificationNotFound(

                mockMvc.perform(

                    delete(BASE_URL + "/{id}", id)

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                employeeToken)));

        Notification saved =
                reloadNotification(id);

        assertFalse(saved.isRead());

        assertFalse(saved.isDeleted());
    }

    // ==========================================
    // TEST 13: CROSS SHOP ISOLATION
    // ==========================================

    @Test
    void test13_shouldRejectOtherShopsEmployeeNotification()
            throws Exception {

        Long id =
                createNotification(
                        externalEmployeeAccount,
                        101L);

        assertNotificationNotFound(

                mockMvc.perform(

                    get(BASE_URL + "/{id}", id)

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                employeeToken)));

        assertNotificationNotFound(

                mockMvc.perform(

                    patch(BASE_URL + "/{id}/read", id)

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                employeeToken)));

        assertNotificationNotFound(

                mockMvc.perform(

                    delete(BASE_URL + "/{id}", id)

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                employeeToken)));

        Notification saved =
                reloadNotification(id);

        assertFalse(saved.isRead());

        assertFalse(saved.isDeleted());
    }

    // ==========================================
    // TEST 14: REQUEST WITHOUT TOKEN
    // ==========================================

    @Test
    void test14_shouldRejectRequestsWithoutToken()
            throws Exception {

        Long id =
                createNotification(employeeAccount, 101L);

        mockMvc.perform(get(BASE_URL))

                .andExpect(status().isUnauthorized());

        mockMvc.perform(
                get(BASE_URL + "/{id}", id))

                .andExpect(status().isUnauthorized());

        mockMvc.perform(
                patch(BASE_URL + "/{id}/read", id))

                .andExpect(status().isUnauthorized());

        mockMvc.perform(
                patch(BASE_URL + "/read-all"))

                .andExpect(status().isUnauthorized());

        mockMvc.perform(
                delete(BASE_URL + "/{id}", id))

                .andExpect(status().isUnauthorized());

        Notification saved =
                reloadNotification(id);

        assertFalse(saved.isRead());

        assertFalse(saved.isDeleted());
    }

    // ==========================================
    // TEST 15: INVALID TOKEN
    // ==========================================

    @Test
    void test15_shouldRejectInvalidJwtToken()
            throws Exception {

        Long id =
                createNotification(employeeAccount, 101L);

        String invalidToken =
                "Bearer invalid-token";

        assertUnauthorized(invalidToken);

        mockMvc.perform(

                patch(BASE_URL + "/{id}/read", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            invalidToken))

                .andExpect(status().isUnauthorized());

        mockMvc.perform(

                delete(BASE_URL + "/{id}", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            invalidToken))

                .andExpect(status().isUnauthorized());

        Notification saved =
                reloadNotification(id);

        assertFalse(saved.isRead());

        assertFalse(saved.isDeleted());
    }

    // ==========================================
    // TEST 16: INACTIVE EMPLOYEE
    // ==========================================

    @Test
    void test16_shouldRejectInactiveEmployee()
            throws Exception {

        Long id =
                createNotification(employeeAccount, 101L);

        employee.setActive(false);

        employeeRepository.saveAndFlush(employee);

        entityManager.clear();

        assertUnauthorized(employeeToken);

        mockMvc.perform(

                patch(BASE_URL + "/{id}/read", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isUnauthorized());

        mockMvc.perform(

                delete(BASE_URL + "/{id}", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isUnauthorized());

        Notification saved =
                reloadNotification(id);

        assertFalse(saved.isRead());

        assertFalse(saved.isDeleted());
    }

    // ==========================================
    // TEST 17: INACTIVE EMPLOYEE ACCOUNT
    // ==========================================

    @Test
    void test17_shouldRejectInactiveEmployeeAccount()
            throws Exception {

        Long id =
                createNotification(employeeAccount, 101L);

        employeeAccount.setActive(false);

        userRepository.saveAndFlush(employeeAccount);

        entityManager.clear();

        assertUnauthorized(employeeToken);

        mockMvc.perform(

                patch(BASE_URL + "/{id}/read", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isUnauthorized());

        mockMvc.perform(

                delete(BASE_URL + "/{id}", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isUnauthorized());

        Notification saved =
                reloadNotification(id);

        assertFalse(saved.isRead());

        assertFalse(saved.isDeleted());
    }

    // ==========================================
    // TEST 18: PASSWORD CHANGE REQUIRED
    // ==========================================

    @Test
    void test18_shouldBlockAllNotificationEndpointsBeforePasswordChange()
            throws Exception {

        Long id =
                createNotification(employeeAccount, 101L);

        employeeAccount.setPasswordChangeRequired(true);

        userRepository.saveAndFlush(employeeAccount);

        entityManager.clear();

        notificationsRequest(employeeToken)

                .andExpect(status().isForbidden())

                .andExpect(
                        jsonPath("$.code")
                            .value("PASSWORD_CHANGE_REQUIRED"));

        mockMvc.perform(

                get(BASE_URL + "/unread")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isForbidden())

                .andExpect(
                        jsonPath("$.code")
                            .value("PASSWORD_CHANGE_REQUIRED"));

        mockMvc.perform(

                get(BASE_URL + "/unread-count")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isForbidden())

                .andExpect(
                        jsonPath("$.code")
                            .value("PASSWORD_CHANGE_REQUIRED"));

        mockMvc.perform(

                get(BASE_URL + "/{id}", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isForbidden())

                .andExpect(
                        jsonPath("$.code")
                            .value("PASSWORD_CHANGE_REQUIRED"));

        mockMvc.perform(

                patch(BASE_URL + "/{id}/read", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isForbidden())

                .andExpect(
                        jsonPath("$.code")
                            .value("PASSWORD_CHANGE_REQUIRED"));

        mockMvc.perform(

                patch(BASE_URL + "/read-all")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isForbidden())

                .andExpect(
                        jsonPath("$.code")
                            .value("PASSWORD_CHANGE_REQUIRED"));

        mockMvc.perform(

                delete(BASE_URL + "/{id}", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isForbidden())

                .andExpect(
                        jsonPath("$.code")
                            .value("PASSWORD_CHANGE_REQUIRED"));

        Notification saved =
                reloadNotification(id);

        assertFalse(saved.isRead());

        assertFalse(saved.isDeleted());
    }

    // ==========================================
    // TEST 19: TOKEN INVALIDATION AFTER DEACTIVATION
    // ==========================================

    @Test
    void test19_shouldInvalidateTokenAfterAccountDeactivation()
            throws Exception {

        Long id =
                createNotification(employeeAccount, 101L);

        Long userId =
                employeeAccount.getId();

        long oldVersion =
                employeeAccount.getTokenVersion();

        notificationsRequest(employeeToken)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.totalElements")
                            .value(1));

        changeAccountStatus("deactivate")

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.accountActive")
                            .value(false));

        User updatedAccount =
                reloadAccount(userId);

        assertFalse(updatedAccount.isActive());

        assertEquals(
                oldVersion + 1,
                updatedAccount.getTokenVersion());

        assertUnauthorized(employeeToken);

        mockMvc.perform(

                patch(BASE_URL + "/{id}/read", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isUnauthorized());

        mockMvc.perform(

                delete(BASE_URL + "/{id}", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isUnauthorized());

        Notification saved =
                reloadNotification(id);

        assertFalse(saved.isRead());

        assertFalse(saved.isDeleted());
    }

    // ==========================================
    // TEST 20: OLD TOKEN AFTER REACTIVATION
    // ==========================================

    @Test
    void test20_shouldRejectOldTokenAfterAccountReactivation()
            throws Exception {

        Long id =
                createNotification(employeeAccount, 101L);

        Long userId =
                employeeAccount.getId();

        String oldToken = employeeToken;

        long oldVersion =
                employeeAccount.getTokenVersion();

        notificationsRequest(oldToken)

                .andExpect(status().isOk());

        changeAccountStatus("deactivate")

                .andExpect(status().isOk());

        reloadAccount(userId);

        assertUnauthorized(oldToken);

        changeAccountStatus("activate")

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.accountActive")
                            .value(true));

        User reactivatedAccount =
                reloadAccount(userId);

        assertTrue(reactivatedAccount.isActive());

        assertEquals(
                oldVersion + 2,
                reactivatedAccount.getTokenVersion());

        assertUnauthorized(oldToken);

        mockMvc.perform(

                patch(BASE_URL + "/{id}/read", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            oldToken))

                .andExpect(status().isUnauthorized());

        mockMvc.perform(

                delete(BASE_URL + "/{id}", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            oldToken))

                .andExpect(status().isUnauthorized());

        Notification saved =
                reloadNotification(id);

        assertFalse(saved.isRead());

        assertFalse(saved.isDeleted());

        String newToken =
                bearer(jwtService.generateToken(
                        reactivatedAccount));

        assertNotEquals(oldToken, newToken);

        notificationsRequest(newToken)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.totalElements")
                            .value(1));

        mockMvc.perform(

                get(BASE_URL + "/{id}", id)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            newToken))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.id")
                            .value(id.intValue()));
    }
}