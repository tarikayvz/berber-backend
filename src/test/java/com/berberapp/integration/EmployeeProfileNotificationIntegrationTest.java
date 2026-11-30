package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

import com.berberapp.dto.NotificationResponse;

import com.berberapp.entity.User;
import com.berberapp.entity.Employee;
import com.berberapp.entity.BarberShop;

import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.NotificationRepository;

import com.berberapp.security.JwtService;
import com.berberapp.service.NotificationService;

@AutoConfigureMockMvc
@Transactional
class EmployeeProfileNotificationIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String OWNER_PATH =
            "/api/owner/employees/{employeeId}";

    private static final String PROFILE_PATH =
            "/api/employee/profile";

    private static final String PASSWORD =
            "GucluSifre123!";

    private static final String ORIGINAL_NAME =
            "Mehmet Yilmaz";

    private static final String ORIGINAL_PHONE =
            "05551234567";

    private static final String ORIGINAL_SPECIALIZATION =
            "Sac Kesimi";

    private static final String ORIGINAL_DESCRIPTION =
            "Deneyimli calisan";

    private static final NotificationType PROFILE_UPDATED =
            NotificationType.EMPLOYEE_PROFILE_UPDATED;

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
    // TEST DATA
    // ==========================================

    private User owner;

    private User anotherOwner;

    private User account;

    private User secondAccount;

    private User anotherAccount;

    private User customer;

    private BarberShop shop;

    private BarberShop anotherShop;

    private Employee employee;

    private String ownerToken;

    private String anotherOwnerToken;

    private String employeeToken;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        owner = createUser(
                "Isletme Sahibi",
                "BARBER_OWNER");

        anotherOwner = createUser(
                "Diger Isletme Sahibi",
                "BARBER_OWNER");

        account = createUser(
                ORIGINAL_NAME,
                "EMPLOYEE");

        secondAccount = createUser(
                "Ahmet Kaya",
                "EMPLOYEE");

        anotherAccount = createUser(
                "Ali Demir",
                "EMPLOYEE");

        customer = createUser(
                "Test Musteri",
                "CUSTOMER");

        shop = createShop(
                owner,
                "Elite Premium Barber");

        anotherShop = createShop(
                anotherOwner,
                "Diger Test Barber");

        employee = createEmployee(
                shop,
                account);

        createEmployee(
                shop,
                secondAccount);

        createEmployee(
                anotherShop,
                anotherAccount);

        ownerToken =
                jwtService.generateToken(owner);

        anotherOwnerToken =
                jwtService.generateToken(anotherOwner);

        employeeToken =
                jwtService.generateToken(account);
    }

    // ==========================================
    // HELPER: CREATE USER
    // ==========================================

    private User createUser(
            String name,
            String role) {

        User user = new User();

        user.setName(name);

        user.setEmail(
                UUID.randomUUID() + "@example.com");

        user.setPassword(
                passwordEncoder.encode(PASSWORD));

        user.setPhone(ORIGINAL_PHONE);

        user.setRole(role);

        user.setActive(true);

        user.setPasswordChangeRequired(false);

        return userRepository.saveAndFlush(user);
    }

    // ==========================================
    // HELPER: CREATE SHOP
    // ==========================================

    private BarberShop createShop(
            User shopOwner,
            String name) {

        BarberShop barberShop = new BarberShop();

        barberShop.setName(name);

        barberShop.setCity("Samsun");

        barberShop.setDistrict("Atakum");

        barberShop.setAddress(
                "Test Mahallesi No 10");

        barberShop.setPhone("05550001122");

        barberShop.setDescription(
                "Test isletmesi");

        barberShop.setOwner(shopOwner);

        return barberShopRepository
                .saveAndFlush(barberShop);
    }

    // ==========================================
    // HELPER: CREATE EMPLOYEE
    // ==========================================

    private Employee createEmployee(
            BarberShop barberShop,
            User employeeAccount) {

        Employee newEmployee = new Employee();

        newEmployee.setName(
                employeeAccount.getName());

        newEmployee.setPhone(
                employeeAccount.getPhone());

        newEmployee.setSpecialization(
                ORIGINAL_SPECIALIZATION);

        newEmployee.setDescription(
                ORIGINAL_DESCRIPTION);

        newEmployee.setActive(true);

        newEmployee.setBarberShop(barberShop);

        newEmployee.setUser(employeeAccount);

        return employeeRepository
                .saveAndFlush(newEmployee);
    }

    // ==========================================
    // HELPER: REQUEST DATA
    // ==========================================

    private String bearer(String token) {

        return "Bearer " + token;
    }

    private String ownerUpdateJson(
            String name,
            String phone,
            String specialization,
            String description) {

        return """
                {
                    "name": "%s",
                    "phone": "%s",
                    "specialization": "%s",
                    "description": "%s"
                }
                """.formatted(
                        name,
                        phone,
                        specialization,
                        description);
    }

    private String originalProfileJson() {

        return ownerUpdateJson(
                ORIGINAL_NAME,
                ORIGINAL_PHONE,
                ORIGINAL_SPECIALIZATION,
                ORIGINAL_DESCRIPTION);
    }

    // ==========================================
    // HELPER: OWNER UPDATE
    // ==========================================

    private ResultActions updateByOwner(
            String token,
            String json)
            throws Exception {

        return mockMvc.perform(
                put(
                        OWNER_PATH,
                        employee.getId())
                .header(
                        "Authorization",
                        bearer(token))
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(json));
    }

    private ResultActions updateByOwner(
            String json)
            throws Exception {

        return updateByOwner(
                ownerToken,
                json);
    }

    // ==========================================
    // HELPER: EMPLOYEE SELF UPDATE
    // ==========================================

    private ResultActions updateOwnProfile(
            String json)
            throws Exception {

        return mockMvc.perform(
                patch(PROFILE_PATH)
                .header(
                        "Authorization",
                        bearer(employeeToken))
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(json));
    }

    // ==========================================
    // HELPER: DATABASE RELOAD
    // ==========================================

    private void flushAndClear() {

        entityManager.flush();

        entityManager.clear();
    }

    private Employee reloadEmployee() {

        flushAndClear();

        return employeeRepository
                .findById(employee.getId())
                .orElseThrow();
    }

    private User reloadAccount() {

        flushAndClear();

        return userRepository
                .findById(account.getId())
                .orElseThrow();
    }

    // ==========================================
    // HELPER: GET NOTIFICATIONS
    // ==========================================

    private List<NotificationResponse>
            getNotifications(User recipient) {

        return notificationService
                .getNotifications(
                        recipient.getEmail(),
                        0,
                        100)
                .getContent();
    }

    private List<NotificationResponse>
            getProfileNotifications(User recipient) {

        return getNotifications(recipient)
                .stream()
                .filter(notification ->
                        notification.getType()
                                == PROFILE_UPDATED)
                .toList();
    }

    // ==========================================
    // HELPER: RECIPIENT ISOLATION
    // ==========================================

    private void assertOtherRecipientsHaveNoNotifications() {

        assertTrue(
                getNotifications(owner).isEmpty());

        assertTrue(
                getNotifications(anotherOwner)
                        .isEmpty());

        assertTrue(
                getNotifications(secondAccount)
                        .isEmpty());

        assertTrue(
                getNotifications(anotherAccount)
                        .isEmpty());

        assertTrue(
                getNotifications(customer)
                        .isEmpty());
    }

    // ==========================================
    // HELPER: ASSERT NOTIFICATION CONTENT
    // ==========================================

    private void assertNotificationContent(
            NotificationResponse notification) {

        assertEquals(
                PROFILE_UPDATED,
                notification.getType());

        assertEquals(
                NotificationReferenceType.EMPLOYEE,
                notification.getReferenceType());

        assertEquals(
                employee.getId(),
                notification.getReferenceId());

        assertNotNull(notification.getId());

        assertNotNull(notification.getTitle());

        assertFalse(
                notification.getTitle().isBlank());

        assertNotNull(notification.getMessage());

        assertFalse(
                notification.getMessage().isBlank());

        assertFalse(notification.isRead());

        assertNull(notification.getReadAt());

        assertNotNull(notification.getCreatedAt());
    }

    // ==========================================
    // HELPER: ASSERT SINGLE NOTIFICATION
    // ==========================================

    private NotificationResponse
            assertSingleNotification() {

        List<NotificationResponse> notifications =
                getProfileNotifications(account);

        assertEquals(
                1,
                notifications.size());

        NotificationResponse notification =
                notifications.get(0);

        assertNotificationContent(notification);

        assertEquals(
                1L,
                notificationService
                        .getUnreadCount(
                                account.getEmail())
                        .getUnreadCount());

        assertOtherRecipientsHaveNoNotifications();

        return notification;
    }

    // ==========================================
    // HELPER: ASSERT NO NOTIFICATION
    // ==========================================

    private void assertNoNotification() {

        assertTrue(
                getNotifications(account)
                        .isEmpty());

        assertOtherRecipientsHaveNoNotifications();
    }

    // ==========================================
    // HELPER: ASSERT SYNCHRONIZED PROFILE
    // ==========================================

    private void assertSynchronizedProfile(
            String expectedName,
            String expectedPhone) {

        Employee savedEmployee =
                reloadEmployee();

        User savedAccount =
                reloadAccount();

        assertEquals(
                expectedName,
                savedEmployee.getName());

        assertEquals(
                expectedName,
                savedAccount.getName());

        assertEquals(
                expectedPhone,
                savedEmployee.getPhone());

        assertEquals(
                expectedPhone,
                savedAccount.getPhone());
    }

    // ==========================================
    // TEST 1
    // OWNER UPDATES EMPLOYEE NAME
    // ==========================================

    @Test
    void shouldNotifyWhenOwnerUpdatesEmployeeName()
            throws Exception {

        updateByOwner(
                ownerUpdateJson(
                        "Mehmet Kaya",
                        ORIGINAL_PHONE,
                        ORIGINAL_SPECIALIZATION,
                        ORIGINAL_DESCRIPTION))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value("Mehmet Kaya"));

        assertSynchronizedProfile(
                "Mehmet Kaya",
                ORIGINAL_PHONE);

        assertSingleNotification();
    }

    // ==========================================
    // TEST 2
    // OWNER UPDATES EMPLOYEE PHONE
    // ==========================================

    @Test
    void shouldNotifyWhenOwnerUpdatesEmployeePhone()
            throws Exception {

        updateByOwner(
                ownerUpdateJson(
                        ORIGINAL_NAME,
                        "05559998877",
                        ORIGINAL_SPECIALIZATION,
                        ORIGINAL_DESCRIPTION))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone")
                        .value("05559998877"));

        assertSynchronizedProfile(
                ORIGINAL_NAME,
                "05559998877");

        assertSingleNotification();
    }

    // ==========================================
    // TEST 3
    // OWNER UPDATES SPECIALIZATION
    // ==========================================

    @Test
    void shouldNotifyWhenSpecializationUpdated()
            throws Exception {

        updateByOwner(
                ownerUpdateJson(
                        ORIGINAL_NAME,
                        ORIGINAL_PHONE,
                        "Sakal Kesimi",
                        ORIGINAL_DESCRIPTION))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specialization")
                        .value("Sakal Kesimi"));

        Employee savedEmployee =
                reloadEmployee();

        assertEquals(
                "Sakal Kesimi",
                savedEmployee.getSpecialization());

        assertSynchronizedProfile(
                ORIGINAL_NAME,
                ORIGINAL_PHONE);

        assertSingleNotification();
    }

    // ==========================================
    // TEST 4
    // OWNER UPDATES DESCRIPTION
    // ==========================================

    @Test
    void shouldNotifyWhenDescriptionUpdated()
            throws Exception {

        updateByOwner(
                ownerUpdateJson(
                        ORIGINAL_NAME,
                        ORIGINAL_PHONE,
                        ORIGINAL_SPECIALIZATION,
                        "Bes yillik deneyime sahip"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description")
                        .value(
                            "Bes yillik deneyime sahip"));

        Employee savedEmployee =
                reloadEmployee();

        assertEquals(
                "Bes yillik deneyime sahip",
                savedEmployee.getDescription());

        assertSingleNotification();
    }

    // ==========================================
    // TEST 5
    // MULTIPLE PROFILE FIELDS
    // ==========================================

    @Test
    void shouldCreateOnlyOneNotificationForMultipleChanges()
            throws Exception {

        updateByOwner(
                ownerUpdateJson(
                        "Mehmet Demir",
                        "05551112233",
                        "Sac ve Sakal",
                        "Uzman berber"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value("Mehmet Demir"))
                .andExpect(jsonPath("$.phone")
                        .value("05551112233"))
                .andExpect(jsonPath("$.specialization")
                        .value("Sac ve Sakal"))
                .andExpect(jsonPath("$.description")
                        .value("Uzman berber"));

        assertSynchronizedProfile(
                "Mehmet Demir",
                "05551112233");

        Employee savedEmployee =
                reloadEmployee();

        assertEquals(
                "Sac ve Sakal",
                savedEmployee.getSpecialization());

        assertEquals(
                "Uzman berber",
                savedEmployee.getDescription());

        assertSingleNotification();
    }

    // ==========================================
    // TEST 6
    // IDENTICAL PROFILE UPDATE
    // ==========================================

    @Test
    void shouldNotNotifyWhenProfileHasNotChanged()
            throws Exception {

        updateByOwner(
                originalProfileJson())

                .andExpect(status().isOk());

        assertSynchronizedProfile(
                ORIGINAL_NAME,
                ORIGINAL_PHONE);

        assertNoNotification();

        String updatedJson =
                ownerUpdateJson(
                        "Mehmet Kaya",
                        ORIGINAL_PHONE,
                        ORIGINAL_SPECIALIZATION,
                        ORIGINAL_DESCRIPTION);

        updateByOwner(updatedJson)

                .andExpect(status().isOk());

        NotificationResponse firstNotification =
                assertSingleNotification();

        updateByOwner(updatedJson)

                .andExpect(status().isOk());

        NotificationResponse remainingNotification =
                assertSingleNotification();

        assertEquals(
                firstNotification.getId(),
                remainingNotification.getId());
    }

    // ==========================================
    // TEST 7
    // WHITESPACE ONLY CHANGE
    // ==========================================

    @Test
    void shouldNotNotifyWhenOnlyWhitespaceChanged()
            throws Exception {

        updateByOwner(
                ownerUpdateJson(
                        "   " + ORIGINAL_NAME + "   ",
                        "   " + ORIGINAL_PHONE + "   ",
                        "   " + ORIGINAL_SPECIALIZATION + "   ",
                        "   " + ORIGINAL_DESCRIPTION + "   "))

                .andExpect(status().isOk());

        Employee savedEmployee =
                reloadEmployee();

        assertEquals(
                ORIGINAL_NAME,
                savedEmployee.getName());

        assertEquals(
                ORIGINAL_PHONE,
                savedEmployee.getPhone());

        assertEquals(
                ORIGINAL_SPECIALIZATION,
                savedEmployee.getSpecialization());

        assertEquals(
                ORIGINAL_DESCRIPTION,
                savedEmployee.getDescription());

        assertNoNotification();
    }

    // ==========================================
    // TEST 8
    // EMPLOYEE UPDATES OWN PROFILE
    // ==========================================

    @Test
    void shouldNotNotifyEmployeeForOwnProfileUpdate()
            throws Exception {

        updateOwnProfile("""
                {
                    "name": "Mehmet Demir",
                    "phone": "05558887766"
                }
                """)

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value("Mehmet Demir"))
                .andExpect(jsonPath("$.phone")
                        .value("05558887766"));

        assertSynchronizedProfile(
                "Mehmet Demir",
                "05558887766");

        Employee savedEmployee =
                reloadEmployee();

        assertEquals(
                ORIGINAL_SPECIALIZATION,
                savedEmployee.getSpecialization());

        assertEquals(
                ORIGINAL_DESCRIPTION,
                savedEmployee.getDescription());

        assertNoNotification();
    }

    // ==========================================
    // TEST 9
    // EMPLOYEE WITHOUT USER ACCOUNT
    // ==========================================

    @Test
    void shouldNotNotifyEmployeeWithoutAccount()
            throws Exception {

        employee.setUser(null);

        employeeRepository.saveAndFlush(employee);

        long notificationCountBefore =
                notificationRepository.count();

        updateByOwner(
                ownerUpdateJson(
                        "Mehmet Kaya",
                        ORIGINAL_PHONE,
                        ORIGINAL_SPECIALIZATION,
                        ORIGINAL_DESCRIPTION))

                .andExpect(status().isOk());

        Employee savedEmployee =
                reloadEmployee();

        assertEquals(
                "Mehmet Kaya",
                savedEmployee.getName());

        assertNull(savedEmployee.getUser());

        User unchangedAccount =
                reloadAccount();

        assertEquals(
                ORIGINAL_NAME,
                unchangedAccount.getName());

        assertEquals(
                notificationCountBefore,
                notificationRepository.count());

        assertOtherRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 10
    // INACTIVE USER ACCOUNT
    // ==========================================

    @Test
    void shouldNotNotifyInactiveEmployeeAccount()
            throws Exception {

        account.setActive(false);

        userRepository.saveAndFlush(account);

        long notificationCountBefore =
                notificationRepository.count();

        updateByOwner(
                ownerUpdateJson(
                        "Mehmet Kaya",
                        "05559998877",
                        ORIGINAL_SPECIALIZATION,
                        ORIGINAL_DESCRIPTION))

                .andExpect(status().isOk());

        assertSynchronizedProfile(
                "Mehmet Kaya",
                "05559998877");

        User savedAccount =
                reloadAccount();

        assertFalse(savedAccount.isActive());

        assertEquals(
                notificationCountBefore,
                notificationRepository.count());

        assertOtherRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 11
    // INACTIVE EMPLOYEE
    // ==========================================

    @Test
    void shouldNotNotifyInactiveEmployee()
            throws Exception {

        employee.setActive(false);

        employeeRepository.saveAndFlush(employee);

        long notificationCountBefore =
                notificationRepository.count();

        updateByOwner(
                ownerUpdateJson(
                        "Mehmet Kaya",
                        ORIGINAL_PHONE,
                        ORIGINAL_SPECIALIZATION,
                        ORIGINAL_DESCRIPTION))

                .andExpect(status().isOk());

        Employee savedEmployee =
                reloadEmployee();

        assertEquals(
                "Mehmet Kaya",
                savedEmployee.getName());

        assertFalse(savedEmployee.isActive());

        assertEquals(
                notificationCountBefore,
                notificationRepository.count());

        assertOtherRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 12
    // UNAUTHORIZED OWNER
    // ==========================================

    @Test
    void shouldNotNotifyWhenUnauthorizedOwnerUpdatesProfile()
            throws Exception {

        updateByOwner(
                anotherOwnerToken,
                ownerUpdateJson(
                        "Yetkisiz Degisiklik",
                        "05550000000",
                        "Yetkisiz Uzmanlik",
                        "Yetkisiz Aciklama"))

                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("EMPLOYEE_NOT_FOUND"));

        assertSynchronizedProfile(
                ORIGINAL_NAME,
                ORIGINAL_PHONE);

        Employee savedEmployee =
                reloadEmployee();

        assertEquals(
                ORIGINAL_SPECIALIZATION,
                savedEmployee.getSpecialization());

        assertEquals(
                ORIGINAL_DESCRIPTION,
                savedEmployee.getDescription());

        assertNoNotification();
    }

    // ==========================================
    // TEST 13
    // INVALID PROFILE DATA
    // ==========================================

    @Test
    void shouldNotNotifyWhenInvalidProfileUpdateRejected()
            throws Exception {

        updateByOwner(
                ownerUpdateJson(
                        "    ",
                        ORIGINAL_PHONE,
                        ORIGINAL_SPECIALIZATION,
                        ORIGINAL_DESCRIPTION))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"));

        assertSynchronizedProfile(
                ORIGINAL_NAME,
                ORIGINAL_PHONE);

        assertNoNotification();
    }

    // ==========================================
    // TEST 14
    // ACCOUNT SYNCHRONIZATION AND PRIVACY
    // ==========================================

    @Test
    void shouldSynchronizeAccountAndProtectPrivateData()
            throws Exception {

        String originalEmail =
                account.getEmail();

        String originalPassword =
                account.getPassword();

        long originalTokenVersion =
                account.getTokenVersion();

        String newName =
                "Mehmet Kaya";

        String newPhone =
                "05559998877";

        String privateDescription =
                "PRIVATE_PROFILE_DESCRIPTION_123";

        updateByOwner(
                ownerUpdateJson(
                        newName,
                        newPhone,
                        "Sac ve Sakal",
                        privateDescription))

                .andExpect(status().isOk());

        assertSynchronizedProfile(
                newName,
                newPhone);

        User savedAccount =
                reloadAccount();

        assertEquals(
                originalEmail,
                savedAccount.getEmail());

        assertEquals(
                originalPassword,
                savedAccount.getPassword());

        assertEquals(
                originalTokenVersion,
                savedAccount.getTokenVersion());

        assertEquals(
                "EMPLOYEE",
                savedAccount.getRole());

        assertTrue(savedAccount.isActive());

        assertFalse(
                savedAccount.isPasswordChangeRequired());

        Employee savedEmployee =
                reloadEmployee();

        assertEquals(
                privateDescription,
                savedEmployee.getDescription());

        assertEquals(
                shop.getId(),
                savedEmployee.getBarberShop().getId());

        assertEquals(
                account.getId(),
                savedEmployee.getUser().getId());

        NotificationResponse notification =
                assertSingleNotification();

        String notificationContent =
                notification.getTitle()
                        + " "
                        + notification.getMessage();

        assertFalse(
                notificationContent
                        .contains(originalEmail));

        assertFalse(
                notificationContent
                        .contains(originalPassword));

        assertFalse(
                notificationContent
                        .contains(newPhone));

        assertFalse(
                notificationContent
                        .contains(privateDescription));

        assertFalse(
                notificationContent
                        .contains(employeeToken));

        // Mevcut JWT profil guncellemesinden
        // sonra da kullanilabilmelidir.

        mockMvc.perform(
                get(PROFILE_PATH)
                .header(
                        "Authorization",
                        bearer(employeeToken)))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value(newName))
                .andExpect(jsonPath("$.phone")
                        .value(newPhone));

        assertOtherRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 15
    // TRANSACTION ROLLBACK
    // ==========================================

    @Test
    void shouldRollbackProfileUpdateAndNotificationTogether()
            throws Exception {

        Long employeeId =
                employee.getId();

        Long accountId =
                account.getId();

        updateByOwner(
                ownerUpdateJson(
                        "Rollback Test",
                        "05550001111",
                        "Rollback Uzmanlik",
                        "Rollback Aciklama"))

                .andExpect(status().isOk());

        assertSynchronizedProfile(
                "Rollback Test",
                "05550001111");

        NotificationResponse notification =
                assertSingleNotification();

        Long notificationId =
                notification.getId();

        assertTrue(
                notificationRepository
                        .existsById(notificationId));

        TestTransaction.flagForRollback();

        TestTransaction.end();

        TestTransaction.start();

        // Test fixture'lari da ayni transaction
        // icinde olusturuldugu icin geri alinir.

        assertFalse(
                employeeRepository
                        .existsById(employeeId));

        assertFalse(
                userRepository
                        .existsById(accountId));

        assertFalse(
                notificationRepository
                        .existsById(notificationId));
    }
}