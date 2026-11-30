package com.berberapp.integration;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import tools.jackson.databind.ObjectMapper;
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
import com.berberapp.entity.User;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.repository.UserRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.security.JwtService;
import jakarta.persistence.EntityManager;
@AutoConfigureMockMvc
@Transactional
class EmployeeSecurityApiIntegrationTest
        extends BaseIntegrationTest {
    private static final String PASSWORD =
            "GucluSifre123!";
    private static final String TEMP_PASSWORD =
            "GeciciSifre123!";
    private static final String NEW_PASSWORD =
            "YeniGucluSifre123!";
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private BarberShopRepository barberShopRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private EntityManager entityManager;
    private User owner;
    private BarberShop shop;
    private Employee employee;
    private String ownerToken;
    // ==========================================
    // TEST SETUP
    // ==========================================
    @BeforeEach
    void setUp() {
        owner = createUser("BARBER_OWNER");
        shop = createShop(owner);
        employee = createEmployee(shop);
        ownerToken = jwtService.generateToken(owner);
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
        user.setName("Test Kullanici");
        user.setEmail(uniqueEmail());
        user.setPassword(
                passwordEncoder.encode(PASSWORD));
        user.setPhone("05551234567");
        user.setRole(role);
        user.setActive(true);
        user.setPasswordChangeRequired(false);
        return userRepository.saveAndFlush(user);
    }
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
    private Employee createEmployee(
            BarberShop barberShop) {
        Employee newEmployee = new Employee();
        newEmployee.setName("Test Calisan");
        newEmployee.setPhone("05559876543");
        newEmployee.setSpecialization("Sac Kesimi");
        newEmployee.setDescription("Test calisan kaydi");
        newEmployee.setActive(true);
        newEmployee.setBarberShop(barberShop);
        return employeeRepository
                .saveAndFlush(newEmployee);
    }
    private User createLinkedEmployeeAccount(
            Employee targetEmployee) {
        User account = createUser("EMPLOYEE");
        account.setName(targetEmployee.getName());
        account.setPhone(targetEmployee.getPhone());
        account.setPassword(
                passwordEncoder.encode(TEMP_PASSWORD));
        account.setPasswordChangeRequired(true);
        account = userRepository.saveAndFlush(account);
        targetEmployee.setUser(account);
        employeeRepository.saveAndFlush(targetEmployee);
        return account;
    }
    private String accountPath(Long employeeId) {
        return "/api/owner/employees/"
                + employeeId
                + "/account";
    }
    private String accountJson(
            String email,
            String temporaryPassword) {
        return """
                {
                    "email": "%s",
                    "temporaryPassword": "%s"
                }
                """.formatted(
                        email,
                        temporaryPassword);
    }
    private String loginJson(
            String email,
            String password) {
        return """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(email, password);
    }
    private String changePasswordJson(
            String currentPassword,
            String newPassword,
            String confirmPassword) {
        return """
                {
                    "currentPassword": "%s",
                    "newPassword": "%s",
                    "confirmPassword": "%s"
                }
                """.formatted(
                        currentPassword,
                        newPassword,
                        confirmPassword);
    }
    private String resetPasswordJson(
            String temporaryPassword) {
        return """
                {
                    "temporaryPassword": "%s"
                }
                """.formatted(temporaryPassword);
    }
    private ResultActions createAccountRequest(
            Long employeeId,
            String token,
            String email,
            String temporaryPassword)
            throws Exception {
        return mockMvc.perform(
                post(accountPath(employeeId))
                    .header(
                            "Authorization",
                            bearer(token))
                    .contentType(
                            MediaType.APPLICATION_JSON)
                    .content(
                            accountJson(
                                    email,
                                    temporaryPassword)));
    }
    private User createEmployeeAccountThroughApi()
            throws Exception {
        String email = uniqueEmail();
        createAccountRequest(
                employee.getId(),
                ownerToken,
                email,
                TEMP_PASSWORD)
                .andExpect(status().isCreated());
        entityManager.flush();
        entityManager.clear();
        return userRepository.findByEmail(email)
                .orElseThrow();
    }
    private Employee reloadEmployee(Long employeeId) {
        entityManager.flush();
        entityManager.clear();
        return employeeRepository
                .findById(employeeId)
                .orElseThrow();
    }
    // ==========================================
    // ACCOUNT CREATION TESTS
    // ==========================================
    @Test
    void test01_ownerShouldCreateEmployeeAccount()
            throws Exception {
        String email = uniqueEmail();
        Long employeeId = employee.getId();
        createAccountRequest(
                employeeId,
                ownerToken,
                email,
                TEMP_PASSWORD)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.employeeId")
                        .value(employeeId.intValue()))
                .andExpect(jsonPath("$.employeeName")
                        .value(employee.getName()))
                .andExpect(jsonPath("$.shopId")
                        .value(shop.getId().intValue()))
                .andExpect(jsonPath("$.employeeActive")
                        .value(true))
                .andExpect(jsonPath("$.accountExists")
                        .value(true))
                .andExpect(jsonPath("$.userId")
                        .isNumber())
                .andExpect(jsonPath("$.email")
                        .value(email))
                .andExpect(jsonPath("$.role")
                        .value("EMPLOYEE"))
                .andExpect(jsonPath("$.accountActive")
                        .value(true))
                .andExpect(jsonPath("$.passwordChangeRequired")
                        .value(true))
                .andExpect(jsonPath("$.loginAllowed")
                        .value(true))
                .andExpect(jsonPath("$.password")
                        .doesNotExist())
                .andExpect(jsonPath("$.temporaryPassword")
                        .doesNotExist())
                .andExpect(jsonPath("$.tokenVersion")
                        .doesNotExist());
        Employee savedEmployee =
                reloadEmployee(employeeId);
        User account = savedEmployee.getUser();
        assertNotNull(account);
        assertEquals(email, account.getEmail());
        assertEquals("EMPLOYEE", account.getRole());
        assertEquals(
                savedEmployee.getName(),
                account.getName());
        assertEquals(
                savedEmployee.getPhone(),
                account.getPhone());
        assertTrue(account.isActive());
        assertTrue(
                account.isPasswordChangeRequired());
        assertEquals(
                0L,
                account.getTokenVersion());
        assertNotEquals(
                TEMP_PASSWORD,
                account.getPassword());
        assertTrue(
                passwordEncoder.matches(
                        TEMP_PASSWORD,
                        account.getPassword()));
    }
    @Test
    void test02_ownerShouldGetEmployeeAccount()
            throws Exception {
        User account =
                createEmployeeAccountThroughApi();
        mockMvc.perform(
                get(accountPath(employee.getId()))
                    .header(
                            "Authorization",
                            bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeId")
                        .value(employee.getId().intValue()))
                .andExpect(jsonPath("$.accountExists")
                        .value(true))
                .andExpect(jsonPath("$.userId")
                        .value(account.getId().intValue()))
                .andExpect(jsonPath("$.email")
                        .value(account.getEmail()))
                .andExpect(jsonPath("$.role")
                        .value("EMPLOYEE"))
                .andExpect(jsonPath("$.accountActive")
                        .value(true))
                .andExpect(jsonPath("$.passwordChangeRequired")
                        .value(true))
                .andExpect(jsonPath("$.loginAllowed")
                        .value(true))
                .andExpect(jsonPath("$.password")
                        .doesNotExist());
    }
    @Test
    void test03_shouldRejectSecondEmployeeAccount()
            throws Exception {
        User firstAccount =
                createEmployeeAccountThroughApi();
        String secondEmail = uniqueEmail();
        createAccountRequest(
                employee.getId(),
                ownerToken,
                secondEmail,
                TEMP_PASSWORD)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status")
                        .value(409))
                .andExpect(jsonPath("$.code")
                        .value(
                            "EMPLOYEE_ACCOUNT_ALREADY_EXISTS"));
        assertFalse(
                userRepository.existsByEmail(
                        secondEmail));
        Employee savedEmployee =
                reloadEmployee(employee.getId());
        assertEquals(
                firstAccount.getId(),
                savedEmployee.getUser().getId());
    }
    @Test
    void test04_shouldRejectDuplicateEmail()
            throws Exception {
        User existingUser =
                createUser("CUSTOMER");
        createAccountRequest(
                employee.getId(),
                ownerToken,
                existingUser.getEmail(),
                TEMP_PASSWORD)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status")
                        .value(409))
                .andExpect(jsonPath("$.code")
                        .value("EMAIL_ALREADY_EXISTS"));
        Employee savedEmployee =
                reloadEmployee(employee.getId());
        assertNull(savedEmployee.getUser());
    }
    @Test
    void test05_shouldRejectInactiveEmployee()
            throws Exception {
        employee.setActive(false);
        employeeRepository.saveAndFlush(employee);
        String email = uniqueEmail();
        createAccountRequest(
                employee.getId(),
                ownerToken,
                email,
                TEMP_PASSWORD)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status")
                        .value(409))
                .andExpect(jsonPath("$.code")
                        .value("EMPLOYEE_INACTIVE"));
        assertFalse(
                userRepository.existsByEmail(email));
        Employee savedEmployee =
                reloadEmployee(employee.getId());
        assertNull(savedEmployee.getUser());
    }
    @Test
    void test06_shouldRejectOtherOwnersEmployee()
            throws Exception {
        User otherOwner =
                createUser("BARBER_OWNER");
        BarberShop otherShop =
                createShop(otherOwner);
        Employee otherEmployee =
                createEmployee(otherShop);
        String email = uniqueEmail();
        createAccountRequest(
                otherEmployee.getId(),
                ownerToken,
                email,
                TEMP_PASSWORD)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status")
                        .value(404))
                .andExpect(jsonPath("$.code")
                        .value("EMPLOYEE_NOT_FOUND"));
        assertFalse(
                userRepository.existsByEmail(email));
        Employee savedEmployee =
                reloadEmployee(otherEmployee.getId());
        assertNull(savedEmployee.getUser());
    }
    // ==========================================
    // ROLE AUTHORIZATION TESTS
    // ==========================================
    @Test
    void test07_customerShouldNotCreateEmployeeAccount()
            throws Exception {
        User customer =
                createUser("CUSTOMER");
        String customerToken =
                jwtService.generateToken(customer);
        String email = uniqueEmail();
        createAccountRequest(
                employee.getId(),
                customerToken,
                email,
                TEMP_PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status")
                        .value(403))
                .andExpect(jsonPath("$.code")
                        .value("FORBIDDEN"));
        assertFalse(
                userRepository.existsByEmail(email));
    }
    @Test
    void test08_employeeShouldNotCreateEmployeeAccount()
            throws Exception {
        Employee anotherEmployee =
                createEmployee(shop);
        User employeeAccount =
                createLinkedEmployeeAccount(
                        anotherEmployee);
        employeeAccount.setPasswordChangeRequired(false);
        employeeAccount =
                userRepository.saveAndFlush(
                        employeeAccount);
        String employeeToken =
                jwtService.generateToken(employeeAccount);
        String email = uniqueEmail();
        createAccountRequest(
                employee.getId(),
                employeeToken,
                email,
                TEMP_PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status")
                        .value(403))
                .andExpect(jsonPath("$.code")
                        .value("FORBIDDEN"));
        assertFalse(
                userRepository.existsByEmail(email));
    }
    @Test
    void test09_adminShouldNotCreateEmployeeAccount()
            throws Exception {
        User admin = createUser("ADMIN");
        String adminToken =
                jwtService.generateToken(admin);
        String email = uniqueEmail();
        createAccountRequest(
                employee.getId(),
                adminToken,
                email,
                TEMP_PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status")
                        .value(403))
                .andExpect(jsonPath("$.code")
                        .value("FORBIDDEN"));
        assertFalse(
                userRepository.existsByEmail(email));
    }
    @Test
    void test10_shouldRejectRequestWithoutToken()
            throws Exception {
        String email = uniqueEmail();
        mockMvc.perform(
                post(accountPath(employee.getId()))
                    .contentType(
                            MediaType.APPLICATION_JSON)
                    .content(
                            accountJson(
                                    email,
                                    TEMP_PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status")
                        .value(401))
                .andExpect(jsonPath("$.code")
                        .value("UNAUTHORIZED"));
        assertFalse(
                userRepository.existsByEmail(email));
    }
    // ==========================================
    // REQUEST VALIDATION TESTS
    // ==========================================
    @Test
    void test11_shouldRejectInvalidEmail()
            throws Exception {
        createAccountRequest(
                employee.getId(),
                ownerToken,
                "invalid-email",
                TEMP_PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status")
                        .value(400))
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.validationErrors.email")
                        .exists());
        Employee savedEmployee =
                reloadEmployee(employee.getId());
        assertNull(savedEmployee.getUser());
    }
    @Test
    void test12_shouldRejectShortTemporaryPassword()
            throws Exception {
        String email = uniqueEmail();
        createAccountRequest(
                employee.getId(),
                ownerToken,
                email,
                "123")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status")
                        .value(400))
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"))
                .andExpect(
                        jsonPath(
                            "$.validationErrors.temporaryPassword")
                            .exists());
        assertFalse(
                userRepository.existsByEmail(email));
        Employee savedEmployee =
                reloadEmployee(employee.getId());
        assertNull(savedEmployee.getUser());
    }
     // ==========================================
     // LOGIN AND PASSWORD HELPER METHODS
     // ==========================================
     private static final String CHANGE_PASSWORD_PATH =
             "/api/employee/change-password";
     private static final String NOTIFICATIONS_PATH =
             "/api/notifications";
     private static final String RESET_PASSWORD =
             "ResetGucluSifre123!";
     private ResultActions loginRequest(
             String email,
             String password) throws Exception {
         return mockMvc.perform(
                 post("/api/auth/login")
                     .contentType(MediaType.APPLICATION_JSON)
                     .content(loginJson(email, password)));
     }
     private String loginAndGetToken(
             String email,
             String password) throws Exception {
         String response = loginRequest(email, password)
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.token").isNotEmpty())
                 .andReturn()
                 .getResponse()
                 .getContentAsString();
         return objectMapper.readTree(response)
                 .get("token")
                 .asText();
     }
     private ResultActions changePasswordRequest(
             String token,
             String currentPassword,
             String newPassword,
             String confirmPassword) throws Exception {
         return mockMvc.perform(
                 patch(CHANGE_PASSWORD_PATH)
                     .header("Authorization", bearer(token))
                     .contentType(MediaType.APPLICATION_JSON)
                     .content(changePasswordJson(
                             currentPassword,
                             newPassword,
                             confirmPassword)));
     }
     private ResultActions resetPasswordRequest(
             String temporaryPassword) throws Exception {
         return mockMvc.perform(
                 patch(accountPath(employee.getId())
                         + "/reset-password")
                     .header("Authorization", bearer(ownerToken))
                     .contentType(MediaType.APPLICATION_JSON)
                     .content(resetPasswordJson(
                             temporaryPassword)));
     }
     private ResultActions notificationsRequest(
             String token) throws Exception {
         return mockMvc.perform(
                 get(NOTIFICATIONS_PATH)
                     .header("Authorization", bearer(token)));
     }
     private User reloadAccount(String email) {
         entityManager.flush();
         entityManager.clear();
         return userRepository.findByEmail(email)
                 .orElseThrow();
     }
     private String completePasswordChange(
             String email) throws Exception {
         String temporaryToken =
                 loginAndGetToken(email, TEMP_PASSWORD);
         changePasswordRequest(
                 temporaryToken,
                 TEMP_PASSWORD,
                 NEW_PASSWORD,
                 NEW_PASSWORD)
                 .andExpect(status().isNoContent());
         return loginAndGetToken(email, NEW_PASSWORD);
     }
 // ==========================================
 // EMPLOYEE LOGIN TESTS
 // ==========================================
 @Test
 void test13_employeeShouldLoginWithTemporaryPassword()
         throws Exception {
     User account = createEmployeeAccountThroughApi();
     loginRequest(account.getEmail(), TEMP_PASSWORD)
             .andExpect(status().isOk())
             .andExpect(jsonPath("$.email")
                     .value(account.getEmail()))
             .andExpect(jsonPath("$.role")
                     .value("EMPLOYEE"))
             .andExpect(jsonPath("$.token")
                     .isNotEmpty())
             .andExpect(jsonPath("$.tokenType")
                     .value("Bearer"))
             .andExpect(jsonPath("$.password")
                     .doesNotExist());
 }
 @Test
 void test14_shouldRejectWrongEmployeePassword()
         throws Exception {
     User account = createEmployeeAccountThroughApi();
     loginRequest(
             account.getEmail(),
             "YanlisSifre123!")
             .andExpect(status().isUnauthorized())
             .andExpect(jsonPath("$.code")
                     .value("INVALID_CREDENTIALS"))
             .andExpect(jsonPath("$.token")
                     .doesNotExist());
 }
 @Test
 void test15_shouldReturnPasswordChangeRequired()
         throws Exception {
     User account = createEmployeeAccountThroughApi();
     loginRequest(account.getEmail(), TEMP_PASSWORD)
             .andExpect(status().isOk())
             .andExpect(jsonPath("$.passwordChangeRequired")
                     .value(true));
 }
 // ==========================================
 // REQUIRED PASSWORD CHANGE TESTS
 // ==========================================
 @Test
 void test16_shouldBlockNotificationsBeforePasswordChange()
         throws Exception {
     User account = createEmployeeAccountThroughApi();
     String token = loginAndGetToken(
             account.getEmail(),
             TEMP_PASSWORD);
     notificationsRequest(token)
             .andExpect(status().isForbidden())
             .andExpect(jsonPath("$.status")
                     .value(403))
             .andExpect(jsonPath("$.code")
                     .value("PASSWORD_CHANGE_REQUIRED"))
             .andExpect(jsonPath("$.path")
                     .value(NOTIFICATIONS_PATH));
 }
 @Test
 void test17_shouldBlockUnreadNotificationCount()
         throws Exception {
     User account = createEmployeeAccountThroughApi();
     String token = loginAndGetToken(
             account.getEmail(),
             TEMP_PASSWORD);
     mockMvc.perform(
             get("/api/notifications/unread-count")
                 .header("Authorization", bearer(token)))
             .andExpect(status().isForbidden())
             .andExpect(jsonPath("$.code")
                     .value("PASSWORD_CHANGE_REQUIRED"));
 }
 @Test
 void test18_shouldAllowPublicEndpointBeforePasswordChange()
         throws Exception {
     User account = createEmployeeAccountThroughApi();
     String token = loginAndGetToken(
             account.getEmail(),
             TEMP_PASSWORD);
     mockMvc.perform(
             get("/api/barbershops")
                 .header("Authorization", bearer(token)))
             .andExpect(status().isOk());
 }
 // ==========================================
 // CHANGE PASSWORD TESTS
 // ==========================================
 @Test
 void test19_employeeShouldChangeTemporaryPassword()
         throws Exception {
     User account = createEmployeeAccountThroughApi();
     String email = account.getEmail();
     String token = loginAndGetToken(
             email,
             TEMP_PASSWORD);
     changePasswordRequest(
             token,
             TEMP_PASSWORD,
             NEW_PASSWORD,
             NEW_PASSWORD)
             .andExpect(status().isNoContent());
     User updatedAccount = reloadAccount(email);
     assertFalse(
             updatedAccount.isPasswordChangeRequired());
     assertTrue(
             passwordEncoder.matches(
                     NEW_PASSWORD,
                     updatedAccount.getPassword()));
     assertFalse(
             passwordEncoder.matches(
                     TEMP_PASSWORD,
                     updatedAccount.getPassword()));
 }
 @Test
 void test20_shouldRejectWrongCurrentPassword()
         throws Exception {
     User account = createEmployeeAccountThroughApi();
     String token = loginAndGetToken(
             account.getEmail(),
             TEMP_PASSWORD);
     changePasswordRequest(
             token,
             "YanlisSifre123!",
             NEW_PASSWORD,
             NEW_PASSWORD)
             .andExpect(status().isBadRequest())
             .andExpect(jsonPath("$.code")
                     .value("INVALID_CURRENT_PASSWORD"));
     User updatedAccount =
             reloadAccount(account.getEmail());
     assertTrue(
             updatedAccount.isPasswordChangeRequired());
     assertTrue(
             passwordEncoder.matches(
                     TEMP_PASSWORD,
                     updatedAccount.getPassword()));
 }
 @Test
 void test21_shouldRejectMismatchedNewPasswords()
         throws Exception {
     User account = createEmployeeAccountThroughApi();
     String token = loginAndGetToken(
             account.getEmail(),
             TEMP_PASSWORD);
     changePasswordRequest(
             token,
             TEMP_PASSWORD,
             NEW_PASSWORD,
             "FarkliSifre123!")
             .andExpect(status().isBadRequest())
             .andExpect(jsonPath("$.code")
                     .value("PASSWORDS_DO_NOT_MATCH"));
 }
 @Test
 void test22_shouldRejectUnchangedPassword()
         throws Exception {
     User account = createEmployeeAccountThroughApi();
     String token = loginAndGetToken(
             account.getEmail(),
             TEMP_PASSWORD);
     changePasswordRequest(
             token,
             TEMP_PASSWORD,
             TEMP_PASSWORD,
             TEMP_PASSWORD)
             .andExpect(status().isBadRequest())
             .andExpect(jsonPath("$.code")
                     .value("PASSWORD_UNCHANGED"));
 }
 @Test
 void test23_shouldRejectOldPasswordAfterChange()
         throws Exception {
     User account = createEmployeeAccountThroughApi();
     String email = account.getEmail();
     completePasswordChange(email);
     loginRequest(email, TEMP_PASSWORD)
             .andExpect(status().isUnauthorized())
             .andExpect(jsonPath("$.code")
                     .value("INVALID_CREDENTIALS"));
 }
 @Test
 void test24_shouldLoginWithNewPassword()
         throws Exception {
     User account = createEmployeeAccountThroughApi();
     String email = account.getEmail();
     completePasswordChange(email);
     loginRequest(email, NEW_PASSWORD)
             .andExpect(status().isOk())
             .andExpect(jsonPath("$.role")
                     .value("EMPLOYEE"))
             .andExpect(jsonPath("$.token")
                     .isNotEmpty());
 }
 @Test
 void test25_shouldClearPasswordChangeRequiredFlag()
         throws Exception {
     User account = createEmployeeAccountThroughApi();
     String email = account.getEmail();
     completePasswordChange(email);
     loginRequest(email, NEW_PASSWORD)
             .andExpect(status().isOk())
             .andExpect(jsonPath("$.passwordChangeRequired")
                     .value(false));
     User updatedAccount = reloadAccount(email);
     assertFalse(
             updatedAccount.isPasswordChangeRequired());
 }
 @Test
 void test26_shouldAllowNotificationsAfterPasswordChange()
         throws Exception {
     User account = createEmployeeAccountThroughApi();
     String newToken = completePasswordChange(
             account.getEmail());
     notificationsRequest(newToken)
             .andExpect(status().isOk());
 }
 // ==========================================
 // TOKEN VERSION SECURITY TESTS
 // ==========================================

 @Test
 void test27_shouldIncrementTokenVersionAfterPasswordChange()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     long oldVersion = account.getTokenVersion();

     completePasswordChange(email);

     User updatedAccount = reloadAccount(email);

     assertEquals(
             oldVersion + 1,
             updatedAccount.getTokenVersion());
 }

 @Test
 void test28_shouldInvalidateOldTokenAfterPasswordChange()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     String oldToken = loginAndGetToken(
             email,
             TEMP_PASSWORD);

     changePasswordRequest(
             oldToken,
             TEMP_PASSWORD,
             NEW_PASSWORD,
             NEW_PASSWORD)

             .andExpect(status().isNoContent());

     reloadAccount(email);

     notificationsRequest(oldToken)

             .andExpect(status().isUnauthorized())

             .andExpect(jsonPath("$.code")
                     .value("UNAUTHORIZED"));
 }

 @Test
 void test29_shouldAcceptNewTokenAfterPasswordChange()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     String oldToken = loginAndGetToken(
             email,
             TEMP_PASSWORD);

     String newToken = completePasswordChange(email);

     User updatedAccount = reloadAccount(email);

     assertNotEquals(oldToken, newToken);

     assertEquals(
             updatedAccount.getTokenVersion(),
             jwtService.extractTokenVersion(newToken));

     assertTrue(
             jwtService.isTokenValid(
                     newToken,
                     updatedAccount));

     assertFalse(
             jwtService.isTokenValid(
                     oldToken,
                     updatedAccount));

     notificationsRequest(newToken)

             .andExpect(status().isOk());
 }

 // ==========================================
 // OWNER PASSWORD RESET TESTS
 // ==========================================

 @Test
 void test30_shouldIncrementTokenVersionAfterReset()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     long oldVersion = account.getTokenVersion();

     resetPasswordRequest(RESET_PASSWORD)

             .andExpect(status().isOk())

             .andExpect(jsonPath("$.passwordChangeRequired")
                     .value(true));

     User updatedAccount = reloadAccount(email);

     assertEquals(
             oldVersion + 1,
             updatedAccount.getTokenVersion());

     assertTrue(
             passwordEncoder.matches(
                     RESET_PASSWORD,
                     updatedAccount.getPassword()));
 }

 @Test
 void test31_shouldInvalidateOldTokenAfterPasswordReset()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     String oldToken = completePasswordChange(email);

     notificationsRequest(oldToken)

             .andExpect(status().isOk());

     resetPasswordRequest(RESET_PASSWORD)

             .andExpect(status().isOk());

     reloadAccount(email);

     notificationsRequest(oldToken)

             .andExpect(status().isUnauthorized())

             .andExpect(jsonPath("$.code")
                     .value("UNAUTHORIZED"));
 }

 @Test
 void test32_shouldLoginWithResetPassword()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     completePasswordChange(email);

     resetPasswordRequest(RESET_PASSWORD)

             .andExpect(status().isOk());

     loginRequest(email, RESET_PASSWORD)

             .andExpect(status().isOk())

             .andExpect(jsonPath("$.role")
                     .value("EMPLOYEE"))

             .andExpect(jsonPath("$.token")
                     .isNotEmpty());

     loginRequest(email, NEW_PASSWORD)

             .andExpect(status().isUnauthorized())

             .andExpect(jsonPath("$.code")
                     .value("INVALID_CREDENTIALS"));
 }

 @Test
 void test33_shouldRequirePasswordChangeAfterReset()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     completePasswordChange(email);

     assertFalse(
             reloadAccount(email)
                     .isPasswordChangeRequired());

     resetPasswordRequest(RESET_PASSWORD)

             .andExpect(status().isOk())

             .andExpect(jsonPath("$.passwordChangeRequired")
                     .value(true));

     User updatedAccount = reloadAccount(email);

     assertTrue(
             updatedAccount.isPasswordChangeRequired());

     loginRequest(email, RESET_PASSWORD)

             .andExpect(status().isOk())

             .andExpect(jsonPath("$.passwordChangeRequired")
                     .value(true));

     String resetToken = loginAndGetToken(
             email,
             RESET_PASSWORD);

     notificationsRequest(resetToken)

             .andExpect(status().isForbidden())

             .andExpect(jsonPath("$.code")
                     .value("PASSWORD_CHANGE_REQUIRED"));
 }

 // ==========================================
 // TOKEN VERSION CONSISTENCY TESTS
 // ==========================================

 @Test
 void test34_shouldNotIncrementVersionOnFailedPasswordChange()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     long oldVersion = account.getTokenVersion();

     String oldPasswordHash = account.getPassword();

     String token = loginAndGetToken(
             email,
             TEMP_PASSWORD);

     changePasswordRequest(
             token,
             "YanlisSifre123!",
             NEW_PASSWORD,
             NEW_PASSWORD)

             .andExpect(status().isBadRequest())

             .andExpect(jsonPath("$.code")
                     .value("INVALID_CURRENT_PASSWORD"));

     User updatedAccount = reloadAccount(email);

     assertEquals(
             oldVersion,
             updatedAccount.getTokenVersion());

     assertEquals(
             oldPasswordHash,
             updatedAccount.getPassword());

     assertTrue(
             updatedAccount.isPasswordChangeRequired());

     assertTrue(
             jwtService.isTokenValid(
                     token,
                     updatedAccount));
 }

 @Test
 void test35_shouldNotIncrementTokenVersionOnNormalLogin()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     long oldVersion = account.getTokenVersion();

     String firstToken = loginAndGetToken(
             email,
             TEMP_PASSWORD);

     String secondToken = loginAndGetToken(
             email,
             TEMP_PASSWORD);

     User updatedAccount = reloadAccount(email);

     assertEquals(
             oldVersion,
             updatedAccount.getTokenVersion());

     assertEquals(
             oldVersion,
             jwtService.extractTokenVersion(firstToken));

     assertEquals(
             oldVersion,
             jwtService.extractTokenVersion(secondToken));

     assertTrue(
             jwtService.isTokenValid(
                     firstToken,
                     updatedAccount));

     assertTrue(
             jwtService.isTokenValid(
                     secondToken,
                     updatedAccount));
 }
 // ==========================================
 // ACCOUNT STATUS HELPER METHODS
 // ==========================================

 private ResultActions changeAccountStatus(
         String action) throws Exception {

     return mockMvc.perform(
             patch(accountPath(employee.getId())
                     + "/" + action)
                 .header(
                         "Authorization",
                         bearer(ownerToken)));
 }

 private ResultActions changeEmployeeStatus(
         String action) throws Exception {

     return mockMvc.perform(
             patch("/api/owner/employees/"
                     + employee.getId()
                     + "/" + action)
                 .header(
                         "Authorization",
                         bearer(ownerToken)));
 }

 private void assertUnauthorizedToken(
         String token) throws Exception {

     notificationsRequest(token)
             .andExpect(status().isUnauthorized())
             .andExpect(jsonPath("$.code")
                     .value("UNAUTHORIZED"));
 }

 private void assertInactiveLogin(
         String email,
         String password) throws Exception {

     loginRequest(email, password)
             .andExpect(status().isUnauthorized())
             .andExpect(jsonPath("$.code")
                     .value("INVALID_CREDENTIALS"))
             .andExpect(jsonPath("$.token")
                     .doesNotExist());
 }

 private void assertForbiddenEndpoint(
         String path,
         String token) throws Exception {

     mockMvc.perform(
             get(path)
                 .header(
                         "Authorization",
                         bearer(token)))

             .andExpect(status().isForbidden())
             .andExpect(jsonPath("$.code")
                     .value("FORBIDDEN"));
 }

 // ==========================================
 // ACCOUNT DEACTIVATION TESTS
 // ==========================================

 @Test
 void test36_ownerShouldDeactivateEmployeeAccount()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     changeAccountStatus("deactivate")

             .andExpect(status().isOk())

             .andExpect(jsonPath("$.accountActive")
                     .value(false))

             .andExpect(jsonPath("$.employeeActive")
                     .value(true))

             .andExpect(jsonPath("$.loginAllowed")
                     .value(false));

     User updatedAccount = reloadAccount(email);

     assertFalse(updatedAccount.isActive());

     Employee updatedEmployee =
             reloadEmployee(employee.getId());

     assertTrue(updatedEmployee.isActive());
 }

 @Test
 void test37_inactiveAccountShouldNotLogin()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     completePasswordChange(email);

     changeAccountStatus("deactivate")
             .andExpect(status().isOk());

     assertInactiveLogin(email, NEW_PASSWORD);
 }

 @Test
 void test38_shouldInvalidateTokenAfterAccountDeactivation()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     String token = completePasswordChange(email);

     notificationsRequest(token)
             .andExpect(status().isOk());

     changeAccountStatus("deactivate")
             .andExpect(status().isOk());

     reloadAccount(email);

     assertUnauthorizedToken(token);
 }

 @Test
 void test39_shouldIncrementVersionAfterAccountDeactivation()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     completePasswordChange(email);

     long oldVersion = reloadAccount(email)
             .getTokenVersion();

     changeAccountStatus("deactivate")
             .andExpect(status().isOk());

     User updatedAccount = reloadAccount(email);

     assertEquals(
             oldVersion + 1,
             updatedAccount.getTokenVersion());

     assertFalse(updatedAccount.isActive());
 }

 // ==========================================
 // ACCOUNT ACTIVATION TESTS
 // ==========================================

 @Test
 void test40_ownerShouldActivateEmployeeAccount()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     completePasswordChange(email);

     changeAccountStatus("deactivate")
             .andExpect(status().isOk());

     long versionAfterDeactivation =
             reloadAccount(email).getTokenVersion();

     changeAccountStatus("activate")

             .andExpect(status().isOk())

             .andExpect(jsonPath("$.accountActive")
                     .value(true))

             .andExpect(jsonPath("$.employeeActive")
                     .value(true))

             .andExpect(jsonPath("$.loginAllowed")
                     .value(true))

             .andExpect(jsonPath("$.passwordChangeRequired")
                     .value(false));

     User updatedAccount = reloadAccount(email);

     assertTrue(updatedAccount.isActive());

     assertEquals(
             versionAfterDeactivation + 1,
             updatedAccount.getTokenVersion());
 }

 @Test
 void test41_oldTokenShouldRemainInvalidAfterActivation()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     String oldToken = completePasswordChange(email);

     changeAccountStatus("deactivate")
             .andExpect(status().isOk());

     changeAccountStatus("activate")
             .andExpect(status().isOk());

     User updatedAccount = reloadAccount(email);

     assertTrue(updatedAccount.isActive());

     assertFalse(
             jwtService.isTokenValid(
                     oldToken,
                     updatedAccount));

     assertUnauthorizedToken(oldToken);
 }

 @Test
 void test42_employeeShouldLoginAfterAccountActivation()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     completePasswordChange(email);

     changeAccountStatus("deactivate")
             .andExpect(status().isOk());

     changeAccountStatus("activate")
             .andExpect(status().isOk());

     String newToken = loginAndGetToken(
             email,
             NEW_PASSWORD);

     User updatedAccount = reloadAccount(email);

     assertTrue(
             jwtService.isTokenValid(
                     newToken,
                     updatedAccount));

     notificationsRequest(newToken)
             .andExpect(status().isOk());
 }

 // ==========================================
 // OPERATIONAL EMPLOYEE STATUS TESTS
 // ==========================================

 @Test
 void test43_ownerShouldDeactivateEmployee()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     completePasswordChange(email);

     long oldVersion = reloadAccount(email)
             .getTokenVersion();

     changeEmployeeStatus("deactivate")

             .andExpect(status().isOk())

             .andExpect(jsonPath("$.active")
                     .value(false));

     Employee updatedEmployee =
             reloadEmployee(employee.getId());

     assertFalse(updatedEmployee.isActive());

     User updatedAccount = reloadAccount(email);

     assertTrue(updatedAccount.isActive());

     assertEquals(
             oldVersion + 1,
             updatedAccount.getTokenVersion());
 }

 @Test
 void test44_inactiveEmployeeShouldNotLogin()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     completePasswordChange(email);

     changeEmployeeStatus("deactivate")
             .andExpect(status().isOk());

     User updatedAccount = reloadAccount(email);

     assertTrue(updatedAccount.isActive());

     assertInactiveLogin(email, NEW_PASSWORD);
 }

 @Test
 void test45_shouldInvalidateTokenAfterEmployeeDeactivation()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     String oldToken = completePasswordChange(email);

     notificationsRequest(oldToken)
             .andExpect(status().isOk());

     changeEmployeeStatus("deactivate")
             .andExpect(status().isOk());

     reloadAccount(email);

     assertUnauthorizedToken(oldToken);
 }

 @Test
 void test46_shouldRejectAccountActivationForInactiveEmployee()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     changeAccountStatus("deactivate")
             .andExpect(status().isOk());

     changeEmployeeStatus("deactivate")
             .andExpect(status().isOk());

     changeAccountStatus("activate")

             .andExpect(status().isConflict())

             .andExpect(jsonPath("$.code")
                     .value("EMPLOYEE_INACTIVE"));

     User updatedAccount = reloadAccount(email);

     assertFalse(updatedAccount.isActive());

     Employee updatedEmployee =
             reloadEmployee(employee.getId());

     assertFalse(updatedEmployee.isActive());
 }

 @Test
 void test47_ownerShouldReactivateEmployee()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     completePasswordChange(email);

     changeEmployeeStatus("deactivate")
             .andExpect(status().isOk());

     long versionAfterDeactivation =
             reloadAccount(email).getTokenVersion();

     changeEmployeeStatus("activate")

             .andExpect(status().isOk())

             .andExpect(jsonPath("$.active")
                     .value(true));

     Employee updatedEmployee =
             reloadEmployee(employee.getId());

     assertTrue(updatedEmployee.isActive());

     User updatedAccount = reloadAccount(email);

     assertTrue(updatedAccount.isActive());

     assertEquals(
             versionAfterDeactivation + 1,
             updatedAccount.getTokenVersion());

     String newToken = loginAndGetToken(
             email,
             NEW_PASSWORD);

     notificationsRequest(newToken)
             .andExpect(status().isOk());
 }

 @Test
 void test48_oldTokenShouldRemainInvalidAfterEmployeeActivation()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String email = account.getEmail();

     String oldToken = completePasswordChange(email);

     changeEmployeeStatus("deactivate")
             .andExpect(status().isOk());

     changeEmployeeStatus("activate")
             .andExpect(status().isOk());

     User updatedAccount = reloadAccount(email);

     assertTrue(updatedAccount.isActive());

     assertFalse(
             jwtService.isTokenValid(
                     oldToken,
                     updatedAccount));

     assertUnauthorizedToken(oldToken);

     String newToken = loginAndGetToken(
             email,
             NEW_PASSWORD);

     notificationsRequest(newToken)
             .andExpect(status().isOk());
 }

 // ==========================================
 // EMPLOYEE ROLE AUTHORIZATION TESTS
 // ==========================================

 @Test
 void test49_employeeShouldNotAccessAdminEndpoints()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String token = completePasswordChange(
             account.getEmail());

     notificationsRequest(token)
             .andExpect(status().isOk());

     assertForbiddenEndpoint(
             "/api/admin/applications",
             token);
 }

 @Test
 void test50_employeeShouldNotAccessOwnerEndpoints()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String token = completePasswordChange(
             account.getEmail());

     notificationsRequest(token)
             .andExpect(status().isOk());

     assertForbiddenEndpoint(
             "/api/owner/shops",
             token);
 }

 @Test
 void test51_employeeShouldNotAccessCustomerEndpoints()
         throws Exception {

     User account = createEmployeeAccountThroughApi();

     String token = completePasswordChange(
             account.getEmail());

     notificationsRequest(token)
             .andExpect(status().isOk());

     assertForbiddenEndpoint(
             "/api/customer/appointments",
             token);
 }

 // ==========================================
 // PASSWORD ENDPOINT ROLE SECURITY TESTS
 // ==========================================

 @Test
 void test52_customerShouldNotAccessEmployeePasswordEndpoint()
         throws Exception {

     User customer = createUser("CUSTOMER");

     String token = jwtService.generateToken(customer);

     String oldPasswordHash = customer.getPassword();

     long oldVersion = customer.getTokenVersion();

     changePasswordRequest(
             token,
             PASSWORD,
             NEW_PASSWORD,
             NEW_PASSWORD)

             .andExpect(status().isForbidden())

             .andExpect(jsonPath("$.code")
                     .value("FORBIDDEN"));

     User updatedCustomer =
             reloadAccount(customer.getEmail());

     assertEquals(
             oldPasswordHash,
             updatedCustomer.getPassword());

     assertEquals(
             oldVersion,
             updatedCustomer.getTokenVersion());
 }

 @Test
 void test53_ownerShouldNotAccessEmployeePasswordEndpoint()
         throws Exception {

     String oldPasswordHash = owner.getPassword();

     long oldVersion = owner.getTokenVersion();

     changePasswordRequest(
             ownerToken,
             PASSWORD,
             NEW_PASSWORD,
             NEW_PASSWORD)

             .andExpect(status().isForbidden())

             .andExpect(jsonPath("$.code")
                     .value("FORBIDDEN"));

     User updatedOwner =
             reloadAccount(owner.getEmail());

     assertEquals(
             oldPasswordHash,
             updatedOwner.getPassword());

     assertEquals(
             oldVersion,
             updatedOwner.getTokenVersion());
 }

 @Test
 void test54_adminShouldNotAccessEmployeePasswordEndpoint()
         throws Exception {

     User admin = createUser("ADMIN");

     String token = jwtService.generateToken(admin);

     String oldPasswordHash = admin.getPassword();

     long oldVersion = admin.getTokenVersion();

     changePasswordRequest(
             token,
             PASSWORD,
             NEW_PASSWORD,
             NEW_PASSWORD)

             .andExpect(status().isForbidden())

             .andExpect(jsonPath("$.code")
                     .value("FORBIDDEN"));

     User updatedAdmin =
             reloadAccount(admin.getEmail());

     assertEquals(
             oldPasswordHash,
             updatedAdmin.getPassword());

     assertEquals(
             oldVersion,
             updatedAdmin.getTokenVersion());
 }

 // ==========================================
 // INVALID TOKEN SECURITY TEST
 // ==========================================

 @Test
 void test55_shouldRejectMalformedJwtToken()
         throws Exception {

     String invalidToken = "invalid.jwt.token";

     notificationsRequest(invalidToken)

             .andExpect(status().isUnauthorized())

             .andExpect(jsonPath("$.status")
                     .value(401))

             .andExpect(jsonPath("$.code")
                     .value("UNAUTHORIZED"));

     changePasswordRequest(
             invalidToken,
             TEMP_PASSWORD,
             NEW_PASSWORD,
             NEW_PASSWORD)

             .andExpect(status().isUnauthorized())

             .andExpect(jsonPath("$.code")
                     .value("UNAUTHORIZED"));
 }
}
