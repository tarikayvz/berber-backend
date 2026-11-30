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
import org.springframework.http.MediaType;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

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
class EmployeeLifecycleIntegrationTest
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
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private EntityManager entityManager;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String TEMP_PASSWORD =
            "GeciciSifre123!";

    private static final String NEW_PASSWORD =
            "YeniSifre456!";

    private static final String RESET_PASSWORD =
            "Sifirlama789!";

    private static final String FINAL_PASSWORD =
            "SonSifre987!";

    private static final String EMPLOYEE_NAME =
            "Mehmet Yilmaz";

    private static final String EMPLOYEE_PHONE =
            "05551234567";

    private static final String LOGIN_URL =
            "/api/auth/login";

    private static final String PROFILE_URL =
            "/api/employee/profile";

    private static final String CHANGE_PASSWORD_URL =
            "/api/employee/change-password";

    // ==========================================
    // TEST DATA
    // ==========================================

    private User owner;

    private BarberShop shop;

    private Long employeeId;

    private String employeeEmail;

    private String ownerToken;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() throws Exception {

        employeeEmail =
                UUID.randomUUID() + "@example.com";

        owner = createOwner();

        shop = createShop();

        ownerToken = "Bearer "
                + jwtService.generateToken(owner);

        employeeId = createEmployee();
    }

    // ==========================================
    // HELPER: CREATE OWNER
    // ==========================================

    private User createOwner() {

        User user = new User();

        user.setName("Test Isletme Sahibi");

        user.setEmail(
                UUID.randomUUID() + "@example.com");

        user.setPhone("05550001122");

        user.setPassword(
                passwordEncoder.encode(
                        "OwnerPassword123!"));

        user.setRole("BARBER_OWNER");

        user.setActive(true);

        user.setPasswordChangeRequired(false);

        return userRepository.saveAndFlush(user);
    }

    // ==========================================
    // HELPER: CREATE SHOP
    // ==========================================

    private BarberShop createShop() {

        BarberShop barberShop = new BarberShop();

        barberShop.setName("Lifecycle Test Barber");

        barberShop.setCity("Samsun");

        barberShop.setDistrict("Atakum");

        barberShop.setAddress("Test Mahallesi No 10");

        barberShop.setPhone("05550001122");

        barberShop.setDescription("Test isletmesi");

        barberShop.setOwner(owner);

        return barberShopRepository
                .saveAndFlush(barberShop);
    }

    // ==========================================
    // HELPER: CREATE EMPLOYEE THROUGH API
    // ==========================================

    private Long createEmployee() throws Exception {

        String json = """
                {
                    "name": "%s",
                    "phone": "%s",
                    "specialization": "Sac Kesimi",
                    "description": "Test calisani"
                }
                """.formatted(
                        EMPLOYEE_NAME,
                        EMPLOYEE_PHONE);

        MvcResult result = mockMvc.perform(

                post("/api/owner/shops/"
                        + shop.getId()
                        + "/employees")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(json))

                .andExpect(status().isCreated())

                .andExpect(
                        jsonPath("$.name")
                            .value(EMPLOYEE_NAME))

                .andExpect(
                        jsonPath("$.active")
                            .value(true))

                .andReturn();

        Number id = JsonPath.read(
                result.getResponse()
                        .getContentAsString(),
                "$.id");

        return id.longValue();
    }

    // ==========================================
    // HELPER: EMPLOYEE PATH
    // ==========================================

    private String employeePath() {

        return "/api/owner/employees/"
                + employeeId;
    }

    private String accountPath() {

        return employeePath() + "/account";
    }

    // ==========================================
    // HELPER: CREATE ACCOUNT REQUEST
    // ==========================================

    private ResultActions createAccountRequest()
            throws Exception {

        String json = """
                {
                    "email": "%s",
                    "temporaryPassword": "%s"
                }
                """.formatted(
                        employeeEmail,
                        TEMP_PASSWORD);

        return mockMvc.perform(

                post(accountPath())

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(json));
    }

    // ==========================================
    // HELPER: CREATE ACCOUNT
    // ==========================================

    private void createAccount() throws Exception {

        createAccountRequest()

                .andExpect(status().isCreated())

                .andExpect(
                        jsonPath("$.accountExists")
                            .value(true))

                .andExpect(
                        jsonPath("$.accountActive")
                            .value(true))

                .andExpect(
                        jsonPath("$.role")
                            .value("EMPLOYEE"))

                .andExpect(
                        jsonPath("$.passwordChangeRequired")
                            .value(true));
    }

    // ==========================================
    // HELPER: RELOAD EMPLOYEE
    // ==========================================

    private Employee reloadEmployee() {

        entityManager.flush();

        entityManager.clear();

        return employeeRepository
                .findById(employeeId)
                .orElseThrow();
    }

    // ==========================================
    // HELPER: RELOAD ACCOUNT
    // ==========================================

    private User reloadAccount() {

        entityManager.flush();

        entityManager.clear();

        return userRepository
                .findByEmail(employeeEmail)
                .orElseThrow();
    }

    // ==========================================
    // HELPER: LOGIN REQUEST
    // ==========================================

    private ResultActions loginRequest(
            String password) throws Exception {

        String json = """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(
                        employeeEmail,
                        password);

        return mockMvc.perform(

                post(LOGIN_URL)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(json));
    }

    // ==========================================
    // HELPER: LOGIN AND GET TOKEN
    // ==========================================

    private String login(
            String password,
            boolean passwordChangeRequired)
            throws Exception {

        MvcResult result = loginRequest(password)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.role")
                            .value("EMPLOYEE"))

                .andExpect(
                        jsonPath("$.tokenType")
                            .value("Bearer"))

                .andExpect(
                        jsonPath("$.passwordChangeRequired")
                            .value(passwordChangeRequired))

                .andExpect(
                        jsonPath("$.token")
                            .isNotEmpty())

                .andReturn();

        String token = JsonPath.read(
                result.getResponse()
                        .getContentAsString(),
                "$.token");

        return "Bearer " + token;
    }

    // ==========================================
    // HELPER: CHANGE PASSWORD REQUEST
    // ==========================================

    private ResultActions changePasswordRequest(
            String token,
            String currentPassword,
            String newPassword,
            String confirmPassword)
            throws Exception {

        String json = """
                {
                    "currentPassword": "%s",
                    "newPassword": "%s",
                    "confirmPassword": "%s"
                }
                """.formatted(
                        currentPassword,
                        newPassword,
                        confirmPassword);

        return mockMvc.perform(

                patch(CHANGE_PASSWORD_URL)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            token)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(json));
    }

    // ==========================================
    // HELPER: CHANGE PASSWORD
    // ==========================================

    private void changePassword(
            String token,
            String currentPassword,
            String newPassword)
            throws Exception {

        changePasswordRequest(
                token,
                currentPassword,
                newPassword,
                newPassword)

                .andExpect(status().isNoContent());
    }

    // ==========================================
    // HELPER: COMPLETE FIRST LOGIN
    // ==========================================

    private String completeFirstLogin()
            throws Exception {

        createAccount();

        String temporaryToken =
                login(TEMP_PASSWORD, true);

        changePassword(
                temporaryToken,
                TEMP_PASSWORD,
                NEW_PASSWORD);

        return login(NEW_PASSWORD, false);
    }

    // ==========================================
    // HELPER: GET PROFILE
    // ==========================================

    private ResultActions profileRequest(
            String token) throws Exception {

        return mockMvc.perform(

                get(PROFILE_URL)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            token));
    }

    // ==========================================
    // HELPER: ASSERT PROFILE ACCESS
    // ==========================================

    private void assertProfileAccessible(
            String token) throws Exception {

        profileRequest(token)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.name")
                            .value(EMPLOYEE_NAME))

                .andExpect(
                        jsonPath("$.phone")
                            .value(EMPLOYEE_PHONE));
    }

    // ==========================================
    // HELPER: ASSERT UNAUTHORIZED
    // ==========================================

    private void assertUnauthorized(
            String token) throws Exception {

        profileRequest(token)

                .andExpect(status().isUnauthorized())

                .andExpect(
                        jsonPath("$.code")
                            .value("UNAUTHORIZED"));
    }

    // ==========================================
    // HELPER: ASSERT INVALID LOGIN
    // ==========================================

    private void assertInvalidLogin(
            String password) throws Exception {

        loginRequest(password)

                .andExpect(status().isUnauthorized())

                .andExpect(
                        jsonPath("$.code")
                            .value("INVALID_CREDENTIALS"));
    }

    // ==========================================
    // HELPER: RESET PASSWORD
    // ==========================================

    private void resetPassword(
            String temporaryPassword)
            throws Exception {

        String json = """
                {
                    "temporaryPassword": "%s"
                }
                """.formatted(temporaryPassword);

        mockMvc.perform(

                patch(accountPath()
                        + "/reset-password")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(json))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.passwordChangeRequired")
                            .value(true));
    }

    // ==========================================
    // HELPER: CHANGE ACCOUNT STATUS
    // ==========================================

    private ResultActions changeAccountStatus(
            String action) throws Exception {

        return mockMvc.perform(

                patch(accountPath() + "/" + action)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken));
    }

    // ==========================================
    // HELPER: CHANGE EMPLOYEE STATUS
    // ==========================================

    private ResultActions changeEmployeeStatus(
            String action) throws Exception {

        return mockMvc.perform(

                patch(employeePath() + "/" + action)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken));
    }

    // ==========================================
    // TEST 01
    // EMPLOYEE WITHOUT LOGIN ACCOUNT
    // ==========================================

    @Test
    void shouldCreateEmployeeWithoutLoginAccount()
            throws Exception {

        Employee employee = reloadEmployee();

        assertEquals(
                EMPLOYEE_NAME,
                employee.getName());

        assertTrue(employee.isActive());

        assertNull(employee.getUser());

        mockMvc.perform(

                get(accountPath())

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.accountExists")
                            .value(false))

                .andExpect(
                        jsonPath("$.employeeActive")
                            .value(true))

                .andExpect(
                        jsonPath("$.loginAllowed")
                            .value(false));

        assertInvalidLogin(TEMP_PASSWORD);
    }

    // ==========================================
    // TEST 02
    // CREATE EMPLOYEE ACCOUNT
    // ==========================================

    @Test
    void shouldCreateAndLinkEmployeeAccount()
            throws Exception {

        createAccount();

        User account = reloadAccount();

        assertEquals(
                employeeEmail,
                account.getEmail());

        assertEquals(
                EMPLOYEE_NAME,
                account.getName());

        assertEquals(
                EMPLOYEE_PHONE,
                account.getPhone());

        assertEquals(
                "EMPLOYEE",
                account.getRole());

        assertTrue(account.isActive());

        assertTrue(
                account.isPasswordChangeRequired());

        assertEquals(
                0L,
                account.getTokenVersion());

        Employee employee = reloadEmployee();

        assertNotNull(employee.getUser());

        assertEquals(
                account.getId(),
                employee.getUser().getId());
    }

    // ==========================================
    // TEST 03
    // PASSWORD HASHING
    // ==========================================

    @Test
    void shouldStoreEncodedTemporaryPassword()
            throws Exception {

        createAccount();

        User account = reloadAccount();

        assertNotEquals(
                TEMP_PASSWORD,
                account.getPassword());

        assertTrue(
                passwordEncoder.matches(
                        TEMP_PASSWORD,
                        account.getPassword()));

        assertFalse(
                passwordEncoder.matches(
                        NEW_PASSWORD,
                        account.getPassword()));

        mockMvc.perform(

                get(accountPath())

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.password")
                            .doesNotHaveJsonPath())

                .andExpect(
                        jsonPath("$.temporaryPassword")
                            .doesNotHaveJsonPath())

                .andExpect(
                        jsonPath("$.tokenVersion")
                            .doesNotHaveJsonPath());
    }

    // ==========================================
    // TEST 04
    // DUPLICATE ACCOUNT CREATION
    // ==========================================

    @Test
    void shouldRejectDuplicateEmployeeAccount()
            throws Exception {

        createAccount();

        User originalAccount = reloadAccount();

        Long originalId = originalAccount.getId();

        String originalHash =
                originalAccount.getPassword();

        long before = userRepository.count();

        createAccountRequest()

                .andExpect(status().isConflict())

                .andExpect(
                        jsonPath("$.code")
                            .value(
                                "EMPLOYEE_ACCOUNT_ALREADY_EXISTS"));

        User remainingAccount = reloadAccount();

        assertEquals(
                originalId,
                remainingAccount.getId());

        assertEquals(
                originalHash,
                remainingAccount.getPassword());

        assertEquals(
                before,
                userRepository.count());
    }

    // ==========================================
    // TEST 05
    // TEMPORARY PASSWORD LOGIN
    // ==========================================

    @Test
    void shouldLoginWithTemporaryPassword()
            throws Exception {

        createAccount();

        String token = login(
                TEMP_PASSWORD,
                true);

        assertNotNull(token);

        assertTrue(token.startsWith("Bearer "));

        assertTrue(
                reloadAccount()
                    .isPasswordChangeRequired());
    }

    // ==========================================
    // TEST 06
    // FORCED PASSWORD CHANGE SECURITY
    // ==========================================

    @Test
    void shouldBlockProtectedEndpointsBeforePasswordChange()
            throws Exception {

        createAccount();

        String token = login(
                TEMP_PASSWORD,
                true);

        String[] protectedPaths = {

                "/api/employee/profile",

                "/api/employee/shop",

                "/api/employee/appointments/today",

                "/api/employee/working-hours",

                "/api/employee/services",

                "/api/employee/leaves",

                "/api/employee/dashboard",

                "/api/notifications",

                "/api/notifications/unread-count"
        };

        for (String path : protectedPaths) {

            mockMvc.perform(

                    get(path)

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                token))

                    .andExpect(status().isForbidden())

                    .andExpect(
                            jsonPath("$.code")
                                .value(
                                    "PASSWORD_CHANGE_REQUIRED"));
        }

        assertTrue(
                reloadAccount()
                    .isPasswordChangeRequired());
    }

    // ==========================================
    // TEST 07
    // INVALID CURRENT PASSWORD
    // ==========================================

    @Test
    void shouldPreserveAccountWhenCurrentPasswordIsWrong()
            throws Exception {

        createAccount();

        String token = login(
                TEMP_PASSWORD,
                true);

        User before = reloadAccount();

        String originalHash =
                before.getPassword();

        long originalVersion =
                before.getTokenVersion();

        changePasswordRequest(
                token,
                "YanlisSifre123!",
                NEW_PASSWORD,
                NEW_PASSWORD)

                .andExpect(status().isBadRequest())

                .andExpect(
                        jsonPath("$.code")
                            .value("INVALID_CURRENT_PASSWORD"));

        User after = reloadAccount();

        assertEquals(
                originalHash,
                after.getPassword());

        assertEquals(
                originalVersion,
                after.getTokenVersion());

        assertTrue(
                after.isPasswordChangeRequired());

        profileRequest(token)

                .andExpect(status().isForbidden())

                .andExpect(
                        jsonPath("$.code")
                            .value("PASSWORD_CHANGE_REQUIRED"));
    }

    // ==========================================
    // TEST 08
    // PASSWORD CONFIRMATION MISMATCH
    // ==========================================

    @Test
    void shouldPreserveAccountWhenPasswordsDoNotMatch()
            throws Exception {

        createAccount();

        String token = login(
                TEMP_PASSWORD,
                true);

        User before = reloadAccount();

        String originalHash =
                before.getPassword();

        long originalVersion =
                before.getTokenVersion();

        changePasswordRequest(
                token,
                TEMP_PASSWORD,
                NEW_PASSWORD,
                FINAL_PASSWORD)

                .andExpect(status().isBadRequest())

                .andExpect(
                        jsonPath("$.code")
                            .value("PASSWORDS_DO_NOT_MATCH"));

        User after = reloadAccount();

        assertEquals(
                originalHash,
                after.getPassword());

        assertEquals(
                originalVersion,
                after.getTokenVersion());

        assertTrue(
                after.isPasswordChangeRequired());
    }

    // ==========================================
    // TEST 09
    // SUCCESSFUL FIRST PASSWORD CHANGE
    // ==========================================

    @Test
    void shouldCompleteFirstPasswordChange()
            throws Exception {

        createAccount();

        String token = login(
                TEMP_PASSWORD,
                true);

        long oldVersion =
                reloadAccount().getTokenVersion();

        changePassword(
                token,
                TEMP_PASSWORD,
                NEW_PASSWORD);

        User account = reloadAccount();

        assertFalse(
                account.isPasswordChangeRequired());

        assertEquals(
                oldVersion + 1,
                account.getTokenVersion());

        assertTrue(
                passwordEncoder.matches(
                        NEW_PASSWORD,
                        account.getPassword()));

        assertFalse(
                passwordEncoder.matches(
                        TEMP_PASSWORD,
                        account.getPassword()));

        assertTrue(account.isActive());

        assertEquals(
                "EMPLOYEE",
                account.getRole());
    }

    // ==========================================
    // TEST 10
    // OLD TOKEN INVALIDATION
    // ==========================================

    @Test
    void shouldInvalidateTemporaryTokenAfterPasswordChange()
            throws Exception {

        createAccount();

        String oldToken = login(
                TEMP_PASSWORD,
                true);

        changePassword(
                oldToken,
                TEMP_PASSWORD,
                NEW_PASSWORD);

        assertUnauthorized(oldToken);

        assertInvalidLogin(TEMP_PASSWORD);

        String newToken = login(
                NEW_PASSWORD,
                false);

        assertNotEquals(
                oldToken,
                newToken);

        assertProfileAccessible(newToken);
    }

    // ==========================================
    // TEST 11
    // COMPLETE FIRST LOGIN WORKFLOW
    // ==========================================

    @Test
    void shouldAccessEmployeeModulesAfterFirstLogin()
            throws Exception {

        String token = completeFirstLogin();

        assertProfileAccessible(token);

        String[] accessiblePaths = {

                "/api/employee/shop",

                "/api/employee/appointments/today",

                "/api/employee/working-hours",

                "/api/employee/services",

                "/api/employee/leaves",

                "/api/employee/dashboard",

                "/api/notifications",

                "/api/notifications/unread-count"
        };

        for (String path : accessiblePaths) {

            mockMvc.perform(

                    get(path)

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                token))

                    .andExpect(status().isOk());
        }

        mockMvc.perform(

                get("/api/notifications/unread-count")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            token))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.unreadCount")
                            .value(0));
    }

    // ==========================================
    // TEST 12
    // OWNER PASSWORD RESET
    // ==========================================

    @Test
    void shouldResetPasswordAndInvalidateExistingToken()
            throws Exception {

        String oldToken = completeFirstLogin();

        long oldVersion =
                reloadAccount().getTokenVersion();

        resetPassword(RESET_PASSWORD);

        User account = reloadAccount();

        assertTrue(
                account.isPasswordChangeRequired());

        assertEquals(
                oldVersion + 1,
                account.getTokenVersion());

        assertTrue(
                passwordEncoder.matches(
                        RESET_PASSWORD,
                        account.getPassword()));

        assertUnauthorized(oldToken);

        assertInvalidLogin(NEW_PASSWORD);

        String resetToken = login(
                RESET_PASSWORD,
                true);

        profileRequest(resetToken)

                .andExpect(status().isForbidden())

                .andExpect(
                        jsonPath("$.code")
                            .value("PASSWORD_CHANGE_REQUIRED"));

        changePassword(
                resetToken,
                RESET_PASSWORD,
                FINAL_PASSWORD);

        assertUnauthorized(resetToken);

        String finalToken = login(
                FINAL_PASSWORD,
                false);

        assertProfileAccessible(finalToken);

        assertEquals(
                oldVersion + 2,
                reloadAccount().getTokenVersion());
    }

    // ==========================================
    // TEST 13
    // ACCOUNT DEACTIVATION
    // ==========================================

    @Test
    void shouldDeactivateAccountWithoutDeactivatingEmployee()
            throws Exception {

        String token = completeFirstLogin();

        long oldVersion =
                reloadAccount().getTokenVersion();

        changeAccountStatus("deactivate")

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.accountActive")
                            .value(false))

                .andExpect(
                        jsonPath("$.employeeActive")
                            .value(true))

                .andExpect(
                        jsonPath("$.loginAllowed")
                            .value(false));

        User account = reloadAccount();

        assertFalse(account.isActive());

        assertEquals(
                oldVersion + 1,
                account.getTokenVersion());

        assertTrue(
                reloadEmployee().isActive());

        assertUnauthorized(token);

        assertInvalidLogin(NEW_PASSWORD);

        // Tekrar pasiflestirme token
        // surumunu artirmamalidir.

        changeAccountStatus("deactivate")

                .andExpect(status().isOk());

        assertEquals(
                oldVersion + 1,
                reloadAccount().getTokenVersion());
    }

    // ==========================================
    // TEST 14
    // ACCOUNT REACTIVATION
    // ==========================================

    @Test
    void shouldReactivateAccountWithoutRestoringOldToken()
            throws Exception {

        String oldToken = completeFirstLogin();

        long oldVersion =
                reloadAccount().getTokenVersion();

        changeAccountStatus("deactivate")

                .andExpect(status().isOk());

        assertUnauthorized(oldToken);

        changeAccountStatus("activate")

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.accountActive")
                            .value(true))

                .andExpect(
                        jsonPath("$.loginAllowed")
                            .value(true));

        User account = reloadAccount();

        assertTrue(account.isActive());

        assertFalse(
                account.isPasswordChangeRequired());

        assertEquals(
                oldVersion + 2,
                account.getTokenVersion());

        assertUnauthorized(oldToken);

        String newToken = login(
                NEW_PASSWORD,
                false);

        assertProfileAccessible(newToken);

        // Tekrar etkinlestirme yeni
        // tokeni gecersiz kilmamalidir.

        changeAccountStatus("activate")

                .andExpect(status().isOk());

        assertEquals(
                oldVersion + 2,
                reloadAccount().getTokenVersion());

        assertProfileAccessible(newToken);
    }

    // ==========================================
    // TEST 15
    // EMPLOYEE DEACTIVATION AND REACTIVATION
    // ==========================================

    @Test
    void shouldPreserveAccountStatusWhenEmployeeStatusChanges()
            throws Exception {

        String oldToken = completeFirstLogin();

        long oldVersion =
                reloadAccount().getTokenVersion();

        changeEmployeeStatus("deactivate")

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.active")
                            .value(false));

        Employee inactiveEmployee =
                reloadEmployee();

        assertFalse(
                inactiveEmployee.isActive());

        User account = reloadAccount();

        // Calisan ve giris hesabi
        // aktiflikleri birbirinden bagimsizdir.

        assertTrue(account.isActive());

        assertEquals(
                oldVersion + 1,
                account.getTokenVersion());

        assertUnauthorized(oldToken);

        assertInvalidLogin(NEW_PASSWORD);

        changeEmployeeStatus("activate")

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.active")
                            .value(true));

        assertTrue(
                reloadEmployee().isActive());

        assertTrue(
                reloadAccount().isActive());

        assertEquals(
                oldVersion + 2,
                reloadAccount().getTokenVersion());

        assertUnauthorized(oldToken);

        String newToken = login(
                NEW_PASSWORD,
                false);

        assertProfileAccessible(newToken);
    }
}