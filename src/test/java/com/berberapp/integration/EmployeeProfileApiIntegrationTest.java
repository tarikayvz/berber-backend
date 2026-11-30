package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

import com.berberapp.entity.User;
import com.berberapp.entity.Employee;
import com.berberapp.entity.BarberShop;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.BarberShopRepository;

import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Transactional
class EmployeeProfileApiIntegrationTest
        extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private BarberShopRepository barberShopRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private EntityManager entityManager;

    private User owner;
    private User account;
    private Employee employee;
    private BarberShop shop;

    private String employeeToken;
    private String ownerToken;

    private static final String PROFILE_PATH =
        "/api/employee/profile";

    private static final String SHOP_PATH =
        "/api/employee/shop";

    private static final String PASSWORD =
        "GucluSifre123!";

    private static final String ORIGINAL_NAME =
        "Mehmet Yilmaz";

    private static final String ORIGINAL_PHONE =
        "05551234567";

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        owner = createUser("BARBER_OWNER");

        shop = createShop(owner);

        account = createUser("EMPLOYEE");

        employee = createEmployee(shop, account);

        employeeToken =
            jwtService.generateToken(account);

        ownerToken =
            jwtService.generateToken(owner);
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private String uniqueEmail() {

        return UUID.randomUUID()
            + "@example.com";
    }

    private String bearer(String token) {

        return "Bearer " + token;
    }

    private User createUser(String role) {

        User user = new User();

        user.setName(ORIGINAL_NAME);
        user.setEmail(uniqueEmail());

        user.setPassword(
            passwordEncoder.encode(PASSWORD));

        user.setPhone(ORIGINAL_PHONE);
        user.setRole(role);
        user.setActive(true);
        user.setPasswordChangeRequired(false);

        return userRepository.saveAndFlush(user);
    }

    private BarberShop createShop(User owner) {

        BarberShop shop = new BarberShop();

        shop.setName("Elite Premium Barber");
        shop.setCity("Samsun");
        shop.setDistrict("Atakum");
        shop.setAddress("Test Mahallesi No 10");
        shop.setPhone("05550001122");
        shop.setDescription("Test isletmesi");
        shop.setOwner(owner);

        return barberShopRepository
            .saveAndFlush(shop);
    }

    private Employee createEmployee(
            BarberShop shop,
            User account) {

        Employee employee = new Employee();

        employee.setName(ORIGINAL_NAME);
        employee.setPhone(ORIGINAL_PHONE);
        employee.setSpecialization("Sac Kesimi");
        employee.setDescription("Deneyimli calisan");
        employee.setActive(true);
        employee.setBarberShop(shop);
        employee.setUser(account);

        return employeeRepository
            .saveAndFlush(employee);
    }

    private ResultActions getProfile(String token)
            throws Exception {

        return mockMvc.perform(
            get(PROFILE_PATH)
                .header(
                    "Authorization",
                    bearer(token)));
    }

    private ResultActions getShop(String token)
            throws Exception {

        return mockMvc.perform(
            get(SHOP_PATH)
                .header(
                    "Authorization",
                    bearer(token)));
    }

    private ResultActions updateProfile(
            String token,
            String json) throws Exception {

        return mockMvc.perform(
            patch(PROFILE_PATH)
                .header(
                    "Authorization",
                    bearer(token))
                .contentType(
                    MediaType.APPLICATION_JSON)
                .content(json));
    }

    private ResultActions updateEmployeeByOwner(
            Long employeeId,
            String token,
            String json) throws Exception {

        return mockMvc.perform(
            put("/api/owner/employees/"
                + employeeId)
                .header(
                    "Authorization",
                    bearer(token))
                .contentType(
                    MediaType.APPLICATION_JSON)
                .content(json));
    }

    private void flushAndClear() {

        entityManager.flush();
        entityManager.clear();
    }

    private User reloadAccount() {

        flushAndClear();

        return userRepository
            .findById(account.getId())
            .orElseThrow();
    }

    private Employee reloadEmployee() {

        flushAndClear();

        return employeeRepository
            .findById(employee.getId())
            .orElseThrow();
    }

    private String ownerUpdateJson(
            String name,
            String phone) {

        return """
            {
                "name": "%s",
                "phone": "%s",
                "specialization": "Sac Kesimi",
                "description": "Deneyimli calisan"
            }
            """.formatted(name, phone);
    }

    // ==========================================
    // PROFILE TESTS
    // ==========================================

    // TEST 1

    @Test
    void shouldReturnEmployeeProfile()
            throws Exception {

        getProfile(employeeToken)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.employeeId")
                .value(employee.getId().intValue()))

            .andExpect(jsonPath("$.userId")
                .value(account.getId().intValue()))

            .andExpect(jsonPath("$.name")
                .value(ORIGINAL_NAME))

            .andExpect(jsonPath("$.email")
                .value(account.getEmail()))

            .andExpect(jsonPath("$.phone")
                .value(ORIGINAL_PHONE))

            .andExpect(jsonPath("$.role")
                .value("EMPLOYEE"));
    }

    // TEST 2

    @Test
    void shouldReturnProfessionalInformation()
            throws Exception {

        getProfile(employeeToken)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.specialization")
                .value("Sac Kesimi"))

            .andExpect(jsonPath("$.description")
                .value("Deneyimli calisan"));
    }

    // TEST 3

    @Test
    void shouldReturnProfileAccountStatus()
            throws Exception {

        getProfile(employeeToken)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.employeeActive")
                .value(true))

            .andExpect(jsonPath("$.accountActive")
                .value(true))

            .andExpect(
                jsonPath("$.passwordChangeRequired")
                    .value(false))

            .andExpect(jsonPath("$.shopId")
                .value(shop.getId().intValue()))

            .andExpect(jsonPath("$.shopName")
                .value("Elite Premium Barber"));
    }

    // TEST 4

    @Test
    void shouldNotExposeSensitiveAccountFields()
            throws Exception {

        getProfile(employeeToken)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.password")
                .doesNotExist())

            .andExpect(jsonPath("$.tokenVersion")
                .doesNotExist())

            .andExpect(jsonPath("$.user")
                .doesNotExist())

            .andExpect(jsonPath("$.token")
                .doesNotExist());
    }

    // ==========================================
    // SHOP TESTS
    // ==========================================

    // TEST 5

    @Test
    void shouldReturnEmployeeShop()
            throws Exception {

        getShop(employeeToken)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.shopId")
                .value(shop.getId().intValue()))

            .andExpect(jsonPath("$.name")
                .value("Elite Premium Barber"));
    }

    // TEST 6

    @Test
    void shouldReturnShopAddress()
            throws Exception {

        getShop(employeeToken)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.city")
                .value("Samsun"))

            .andExpect(jsonPath("$.district")
                .value("Atakum"))

            .andExpect(jsonPath("$.address")
                .value("Test Mahallesi No 10"));
    }

    // TEST 7

    @Test
    void shouldReturnShopContactInformation()
            throws Exception {

        getShop(employeeToken)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.phone")
                .value("05550001122"))

            .andExpect(jsonPath("$.description")
                .value("Test isletmesi"))

            .andExpect(jsonPath("$.owner")
                .doesNotExist())

            .andExpect(jsonPath("$.password")
                .doesNotExist());
    }

    // ==========================================
    // PROFILE UPDATE TESTS
    // ==========================================

    // TEST 8

    @Test
    void shouldUpdateEmployeeName()
            throws Exception {

        updateProfile(employeeToken, """
            {
                "name": "Ali Demir"
            }
            """)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.name")
                .value("Ali Demir"))

            .andExpect(jsonPath("$.phone")
                .value(ORIGINAL_PHONE));
    }

    // TEST 9

    @Test
    void shouldUpdateEmployeePhone()
            throws Exception {

        updateProfile(employeeToken, """
            {
                "phone": "05559998877"
            }
            """)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.phone")
                .value("05559998877"))

            .andExpect(jsonPath("$.name")
                .value(ORIGINAL_NAME));
    }

    // TEST 10

    @Test
    void shouldUpdateNameAndPhoneTogether()
            throws Exception {

        updateProfile(employeeToken, """
            {
                "name": "Ali Demir",
                "phone": "05558887766"
            }
            """)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.name")
                .value("Ali Demir"))

            .andExpect(jsonPath("$.phone")
                .value("05558887766"));
    }

    // TEST 11

    @Test
    void shouldTrimProfileFields()
            throws Exception {

        updateProfile(employeeToken, """
            {
                "name": "   Ali Demir   ",
                "phone": "   05558887766   "
            }
            """)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.name")
                .value("Ali Demir"))

            .andExpect(jsonPath("$.phone")
                .value("05558887766"));
    }

    // TEST 12

    @Test
    void shouldPreserveProfessionalInformation()
            throws Exception {

        updateProfile(employeeToken, """
            {
                "name": "Ali Demir"
            }
            """)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.specialization")
                .value("Sac Kesimi"))

            .andExpect(jsonPath("$.description")
                .value("Deneyimli calisan"))

            .andExpect(jsonPath("$.shopId")
                .value(shop.getId().intValue()));
    }

    // TEST 13

    @Test
    void shouldAcceptExistingTokenAfterProfileUpdate()
            throws Exception {

        updateProfile(employeeToken, """
            {
                "name": "Ali Demir"
            }
            """)

            .andExpect(status().isOk());

        flushAndClear();

        getProfile(employeeToken)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.name")
                .value("Ali Demir"));
    }

    // ==========================================
    // VALIDATION TESTS
    // ==========================================

    // TEST 14

    @Test
    void shouldRejectEmptyProfileRequest()
            throws Exception {

        updateProfile(employeeToken, "{}")

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("NO_PROFILE_FIELDS_PROVIDED"));
    }

    // TEST 15

    @Test
    void shouldRejectBlankName()
            throws Exception {

        updateProfile(employeeToken, """
            {
                "name": "    "
            }
            """)

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("VALIDATION_ERROR"));
    }

    // TEST 16

    @Test
    void shouldRejectBlankPhone()
            throws Exception {

        updateProfile(employeeToken, """
            {
                "phone": "    "
            }
            """)

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("VALIDATION_ERROR"));
    }

    // TEST 17

    @Test
    void shouldRejectTooLongName()
            throws Exception {

        String json = """
            {
                "name": "%s"
            }
            """.formatted("A".repeat(256));

        updateProfile(employeeToken, json)

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("VALIDATION_ERROR"));
    }

    // TEST 18

    @Test
    void shouldRejectTooLongPhone()
            throws Exception {

        String json = """
            {
                "phone": "%s"
            }
            """.formatted("1".repeat(31));

        updateProfile(employeeToken, json)

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("VALIDATION_ERROR"));
    }

    // ==========================================
    // SECURITY TESTS
    // ==========================================

    // TEST 19

    @Test
    void shouldRejectUnauthenticatedProfileRequest()
            throws Exception {

        mockMvc.perform(get(PROFILE_PATH))

            .andExpect(status().isUnauthorized())

            .andExpect(jsonPath("$.code")
                .value("UNAUTHORIZED"));
    }

    // TEST 20

    @Test
    void shouldRejectInvalidToken()
            throws Exception {

        getProfile("invalid.jwt.token")

            .andExpect(status().isUnauthorized())

            .andExpect(jsonPath("$.code")
                .value("UNAUTHORIZED"));
    }

    // TEST 21

    @Test
    void shouldRejectCustomerRole()
            throws Exception {

        User customer = createUser("CUSTOMER");

        String token =
            jwtService.generateToken(customer);

        getProfile(token)

            .andExpect(status().isForbidden())

            .andExpect(jsonPath("$.code")
                .value("FORBIDDEN"));

        getShop(token)

            .andExpect(status().isForbidden());

        updateProfile(token, """
            {
                "name": "Yetkisiz Kullanici"
            }
            """)

            .andExpect(status().isForbidden());
    }

    // TEST 22

    @Test
    void shouldRejectOwnerRole()
            throws Exception {

        getProfile(ownerToken)

            .andExpect(status().isForbidden())

            .andExpect(jsonPath("$.code")
                .value("FORBIDDEN"));

        getShop(ownerToken)

            .andExpect(status().isForbidden());

        updateProfile(ownerToken, """
            {
                "name": "Yetkisiz Kullanici"
            }
            """)

            .andExpect(status().isForbidden());
    }

    // TEST 23

    @Test
    void shouldRejectAdminRole()
            throws Exception {

        User admin = createUser("ADMIN");

        String token =
            jwtService.generateToken(admin);

        getProfile(token)

            .andExpect(status().isForbidden())

            .andExpect(jsonPath("$.code")
                .value("FORBIDDEN"));

        getShop(token)

            .andExpect(status().isForbidden());

        updateProfile(token, """
            {
                "name": "Yetkisiz Kullanici"
            }
            """)

            .andExpect(status().isForbidden());
    }

    // TEST 24

    @Test
    void shouldRejectRequiredPasswordChange()
            throws Exception {

        account.setPasswordChangeRequired(true);

        userRepository.saveAndFlush(account);

        flushAndClear();

        getProfile(employeeToken)

            .andExpect(status().isForbidden())

            .andExpect(jsonPath("$.code")
                .value("PASSWORD_CHANGE_REQUIRED"));

        getShop(employeeToken)

            .andExpect(status().isForbidden())

            .andExpect(jsonPath("$.code")
                .value("PASSWORD_CHANGE_REQUIRED"));

        updateProfile(employeeToken, """
            {
                "name": "Ali Demir"
            }
            """)

            .andExpect(status().isForbidden())

            .andExpect(jsonPath("$.code")
                .value("PASSWORD_CHANGE_REQUIRED"));
    }

    // TEST 25

    @Test
    void shouldRejectInactiveUserAccount()
            throws Exception {

        account.setActive(false);

        userRepository.saveAndFlush(account);

        flushAndClear();

        getProfile(employeeToken)

            .andExpect(status().isUnauthorized());

        getShop(employeeToken)

            .andExpect(status().isUnauthorized());

        updateProfile(employeeToken, """
            {
                "name": "Ali Demir"
            }
            """)

            .andExpect(status().isUnauthorized());
    }

    // TEST 26

    @Test
    void shouldRejectInactiveEmployee()
            throws Exception {

        employee.setActive(false);

        employeeRepository.saveAndFlush(employee);

        flushAndClear();

        getProfile(employeeToken)

            .andExpect(status().isUnauthorized());

        getShop(employeeToken)

            .andExpect(status().isUnauthorized());

        updateProfile(employeeToken, """
            {
                "name": "Ali Demir"
            }
            """)

            .andExpect(status().isUnauthorized());
    }

    // ==========================================
    // DATABASE SYNCHRONIZATION TESTS
    // ==========================================

    // TEST 27

    @Test
    void shouldSynchronizeEmployeeAndUserTables()
            throws Exception {

        updateProfile(employeeToken, """
            {
                "name": "Ali Demir",
                "phone": "05559998877"
            }
            """)

            .andExpect(status().isOk());

        User savedAccount = reloadAccount();

        Employee savedEmployee = reloadEmployee();

        assertEquals(
            "Ali Demir",
            savedAccount.getName());

        assertEquals(
            "Ali Demir",
            savedEmployee.getName());

        assertEquals(
            "05559998877",
            savedAccount.getPhone());

        assertEquals(
            "05559998877",
            savedEmployee.getPhone());
    }

    // TEST 28

    @Test
    void shouldPreserveSensitiveAccountData()
            throws Exception {

        String originalEmail =
            account.getEmail();

        String originalPassword =
            account.getPassword();

        long originalTokenVersion =
            account.getTokenVersion();

        updateProfile(employeeToken, """
            {
                "name": "Ali Demir",
                "phone": "05559998877"
            }
            """)

            .andExpect(status().isOk());

        User savedAccount = reloadAccount();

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
    }

    // TEST 29

    @Test
    void shouldSynchronizeProfileUpdatedByOwner()
            throws Exception {

        updateEmployeeByOwner(
            employee.getId(),
            ownerToken,
            ownerUpdateJson(
                "Isletme Sahibinin Guncelledigi Isim",
                "05551112233"))

            .andExpect(status().isOk());

        User savedAccount = reloadAccount();

        Employee savedEmployee = reloadEmployee();

        assertEquals(
            "Isletme Sahibinin Guncelledigi Isim",
            savedAccount.getName());

        assertEquals(
            savedAccount.getName(),
            savedEmployee.getName());

        assertEquals(
            "05551112233",
            savedAccount.getPhone());

        assertEquals(
            savedAccount.getPhone(),
            savedEmployee.getPhone());

        getProfile(employeeToken)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.name")
                .value(
                    "Isletme Sahibinin Guncelledigi Isim"))

            .andExpect(jsonPath("$.phone")
                .value("05551112233"));
    }

    // TEST 30

    @Test
    void shouldPreventUnauthorizedProfileFieldChanges()
            throws Exception {

        String originalEmail =
            account.getEmail();

        String originalPassword =
            account.getPassword();

        long originalTokenVersion =
            account.getTokenVersion();

        Long originalShopId =
            shop.getId();

        Long originalEmployeeId =
            employee.getId();

        Long originalUserId =
            account.getId();

        String json = """
            {
                "name": "Ali Demir",
                "role": "ADMIN",
                "email": "admin@example.com",
                "password": "HackedPassword",
                "tokenVersion": 999,
                "shopId": 999,
                "employeeId": 999,
                "userId": 999,
                "accountActive": false,
                "employeeActive": false,
                "passwordChangeRequired": true,
                "specialization": "Yetkisiz Uzmanlik",
                "description": "Yetkisiz Aciklama"
            }
            """;

        int responseStatus =
            updateProfile(employeeToken, json)

                .andReturn()
                .getResponse()
                .getStatus();

        // Jackson bilinmeyen alanlari reddedebilir
        // veya yok sayabilir.

        assertTrue(
            responseStatus == 200
                || responseStatus == 400);

        User savedAccount = reloadAccount();

        Employee savedEmployee = reloadEmployee();

        assertEquals(
            originalUserId,
            savedAccount.getId());

        assertEquals(
            originalEmployeeId,
            savedEmployee.getId());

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

        assertTrue(savedEmployee.isActive());

        assertFalse(
            savedAccount.isPasswordChangeRequired());

        assertEquals(
            originalShopId,
            savedEmployee.getBarberShop().getId());

        assertEquals(
            originalUserId,
            savedEmployee.getUser().getId());

        assertEquals(
            "Sac Kesimi",
            savedEmployee.getSpecialization());

        assertEquals(
            "Deneyimli calisan",
            savedEmployee.getDescription());

        if (responseStatus == 200) {

            assertEquals(
                "Ali Demir",
                savedAccount.getName());

            assertEquals(
                "Ali Demir",
                savedEmployee.getName());

        } else {

            assertEquals(
                ORIGINAL_NAME,
                savedAccount.getName());

            assertEquals(
                ORIGINAL_NAME,
                savedEmployee.getName());
        }
    }
}