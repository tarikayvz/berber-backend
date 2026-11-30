package com.berberapp.security;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.test.util.ReflectionTestUtils;

import com.berberapp.entity.User;
import com.berberapp.entity.Employee;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.EmployeeRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    private static final Long USER_ID = 1L;

    private static final String EMAIL =
            "test@example.com";

    private static final String PASSWORD =
            "encoded-password";

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    private CustomUserDetailsService
            userDetailsService;

    private User user;

    private Employee employee;

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        userDetailsService =
                new CustomUserDetailsService(
                        userRepository,
                        employeeRepository);

        user = createUser("CUSTOMER");

        employee = createEmployee();
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private User createUser(String role) {

        User testUser = new User();

        ReflectionTestUtils.setField(
                testUser,
                "id",
                USER_ID);

        testUser.setName("Test User");

        testUser.setEmail(EMAIL);

        testUser.setPassword(PASSWORD);

        testUser.setPhone("05551234567");

        testUser.setRole(role);

        testUser.setActive(true);

        testUser.setPasswordChangeRequired(false);

        return testUser;
    }

    private Employee createEmployee() {

        Employee testEmployee = new Employee();

        testEmployee.setName("Test Employee");

        testEmployee.setActive(true);

        testEmployee.setUser(user);

        return testEmployee;
    }

    private void mockExistingUser() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));
    }

    private void mockExistingEmployee() {

        when(employeeRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(employee));
    }

    // ==========================================
    // ACTIVE USER TESTS
    // ==========================================

    @Test
    void test01_loadActiveUser_shouldReturnCustomer() {

        user.setRole("CUSTOMER");

        mockExistingUser();

        User result =
                userDetailsService.loadActiveUser(EMAIL);

        assertNotNull(result);

        assertSame(user, result);

        assertEquals(
                "CUSTOMER",
                result.getRole());

        verify(userRepository)
                .findByEmail(EMAIL);

        verifyNoInteractions(employeeRepository);
    }

    @Test
    void test02_loadActiveUser_shouldReturnAdmin() {

        user.setRole("ADMIN");

        mockExistingUser();

        User result =
                userDetailsService.loadActiveUser(EMAIL);

        assertSame(user, result);

        assertEquals(
                "ADMIN",
                result.getRole());

        verifyNoInteractions(employeeRepository);
    }

    @Test
    void test03_loadActiveUser_shouldReturnBarberOwner() {

        user.setRole("BARBER_OWNER");

        mockExistingUser();

        User result =
                userDetailsService.loadActiveUser(EMAIL);

        assertSame(user, result);

        assertEquals(
                "BARBER_OWNER",
                result.getRole());

        verifyNoInteractions(employeeRepository);
    }

    @Test
    void test04_loadActiveUser_shouldReturnEmployee() {

        user.setRole("EMPLOYEE");

        mockExistingUser();

        mockExistingEmployee();

        User result =
                userDetailsService.loadActiveUser(EMAIL);

        assertSame(user, result);

        assertEquals(
                "EMPLOYEE",
                result.getRole());

        verify(employeeRepository)
                .findByUserId(USER_ID);
    }

    // ==========================================
    // EMAIL VALIDATION TESTS
    // ==========================================

    @Test
    void test05_loadActiveUser_shouldRejectNullEmail() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService
                        .loadActiveUser(null));

        verifyNoInteractions(
                userRepository,
                employeeRepository);
    }

    @Test
    void test06_loadActiveUser_shouldRejectEmptyEmail() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService
                        .loadActiveUser(""));

        verifyNoInteractions(
                userRepository,
                employeeRepository);
    }

    @Test
    void test07_loadActiveUser_shouldRejectBlankEmail() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService
                        .loadActiveUser("   "));

        verifyNoInteractions(
                userRepository,
                employeeRepository);
    }

    @Test
    void test08_loadActiveUser_shouldRejectMissingUser() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        UsernameNotFoundException exception =
                assertThrows(
                        UsernameNotFoundException.class,
                        () -> userDetailsService
                                .loadActiveUser(EMAIL));

        assertEquals(
                "Kullanici bulunamadi",
                exception.getMessage());

        verifyNoInteractions(employeeRepository);
    }

    // ==========================================
    // ACCOUNT STATUS TESTS
    // ==========================================

    @Test
    void test09_loadActiveUser_shouldRejectInactiveCustomer() {

        user.setActive(false);

        mockExistingUser();

        UsernameNotFoundException exception =
                assertThrows(
                        UsernameNotFoundException.class,
                        () -> userDetailsService
                                .loadActiveUser(EMAIL));

        assertEquals(
                "Kullanici hesabi aktif degil",
                exception.getMessage());

        verifyNoInteractions(employeeRepository);
    }

    @Test
    void test10_loadActiveUser_shouldRejectInactiveAdmin() {

        user.setRole("ADMIN");

        user.setActive(false);

        mockExistingUser();

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService
                        .loadActiveUser(EMAIL));

        verifyNoInteractions(employeeRepository);
    }

    @Test
    void test11_loadActiveUser_shouldRejectInactiveBarberOwner() {

        user.setRole("BARBER_OWNER");

        user.setActive(false);

        mockExistingUser();

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService
                        .loadActiveUser(EMAIL));

        verifyNoInteractions(employeeRepository);
    }

    @Test
    void test12_loadActiveUser_shouldRejectInactiveEmployeeAccount() {

        user.setRole("EMPLOYEE");

        user.setActive(false);

        mockExistingUser();

        UsernameNotFoundException exception =
                assertThrows(
                        UsernameNotFoundException.class,
                        () -> userDetailsService
                                .loadActiveUser(EMAIL));

        assertEquals(
                "Kullanici hesabi aktif degil",
                exception.getMessage());

        verifyNoInteractions(employeeRepository);
    }

    // ==========================================
    // ROLE VALIDATION TESTS
    // ==========================================

    @Test
    void test13_loadActiveUser_shouldRejectInvalidRole() {

        user.setRole("INVALID_ROLE");

        mockExistingUser();

        UsernameNotFoundException exception =
                assertThrows(
                        UsernameNotFoundException.class,
                        () -> userDetailsService
                                .loadActiveUser(EMAIL));

        assertEquals(
                "Kullanici rolu gecersiz",
                exception.getMessage());

        verifyNoInteractions(employeeRepository);
    }

    @Test
    void test14_loadActiveUser_shouldRejectNullRole() {

        user.setRole(null);

        mockExistingUser();

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService
                        .loadActiveUser(EMAIL));

        verifyNoInteractions(employeeRepository);
    }

    @Test
    void test15_loadActiveUser_shouldRejectEmptyRole() {

        user.setRole("");

        mockExistingUser();

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService
                        .loadActiveUser(EMAIL));

        verifyNoInteractions(employeeRepository);
    }

    @Test
    void test16_loadActiveUser_shouldRejectLowercaseRole() {

        user.setRole("employee");

        mockExistingUser();

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService
                        .loadActiveUser(EMAIL));

        verifyNoInteractions(employeeRepository);
    }

    // ==========================================
    // EMPLOYEE ACCOUNT TESTS
    // ==========================================

    @Test
    void test17_loadActiveUser_shouldRejectMissingEmployee() {

        user.setRole("EMPLOYEE");

        mockExistingUser();

        when(employeeRepository.findByUserId(USER_ID))
                .thenReturn(Optional.empty());

        UsernameNotFoundException exception =
                assertThrows(
                        UsernameNotFoundException.class,
                        () -> userDetailsService
                                .loadActiveUser(EMAIL));

        assertEquals(
                "Calisan kaydi bulunamadi",
                exception.getMessage());

        verify(employeeRepository)
                .findByUserId(USER_ID);
    }

    @Test
    void test18_loadActiveUser_shouldRejectInactiveEmployee() {

        user.setRole("EMPLOYEE");

        employee.setActive(false);

        mockExistingUser();

        mockExistingEmployee();

        UsernameNotFoundException exception =
                assertThrows(
                        UsernameNotFoundException.class,
                        () -> userDetailsService
                                .loadActiveUser(EMAIL));

        assertEquals(
                "Calisan aktif durumda degil",
                exception.getMessage());
    }

    @Test
    void test19_loadActiveUser_shouldAllowRequiredPasswordChange() {

        user.setRole("EMPLOYEE");

        user.setPasswordChangeRequired(true);

        mockExistingUser();

        mockExistingEmployee();

        User result =
                userDetailsService.loadActiveUser(EMAIL);

        assertSame(user, result);

        assertTrue(
                result.isPasswordChangeRequired());
    }

    // ==========================================
    // SPRING SECURITY USER DETAILS TESTS
    // ==========================================

    @Test
    void test20_loadUserByUsername_shouldReturnCorrectUsername() {

        mockExistingUser();

        UserDetails result =
                userDetailsService
                        .loadUserByUsername(EMAIL);

        assertEquals(
                EMAIL,
                result.getUsername());

        verify(userRepository, times(1))
                .findByEmail(EMAIL);
    }

    @Test
    void test21_loadUserByUsername_shouldReturnEncodedPassword() {

        mockExistingUser();

        UserDetails result =
                userDetailsService
                        .loadUserByUsername(EMAIL);

        assertEquals(
                PASSWORD,
                result.getPassword());
    }

    @Test
    void test22_loadUserByUsername_shouldReturnCorrectAuthority() {

        user.setRole("CUSTOMER");

        mockExistingUser();

        UserDetails result =
                userDetailsService
                        .loadUserByUsername(EMAIL);

        assertEquals(
                1,
                result.getAuthorities().size());

        assertTrue(
                result.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                "ROLE_CUSTOMER".equals(
                                        authority.getAuthority())));
    }

    @Test
    void test23_loadUserByUsername_shouldReturnEmployeeAuthority() {

        user.setRole("EMPLOYEE");

        mockExistingUser();

        mockExistingEmployee();

        UserDetails result =
                userDetailsService
                        .loadUserByUsername(EMAIL);

        assertEquals(
                1,
                result.getAuthorities().size());

        assertTrue(
                result.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                "ROLE_EMPLOYEE".equals(
                                        authority.getAuthority())));

        verify(employeeRepository, times(1))
                .findByUserId(USER_ID);
    }

    @Test
    void test24_loadUserByUsername_shouldReturnEnabledAccount() {

        mockExistingUser();

        UserDetails result =
                userDetailsService
                        .loadUserByUsername(EMAIL);

        assertAll(
                () -> assertTrue(
                        result.isEnabled()),

                () -> assertTrue(
                        result.isAccountNonExpired()),

                () -> assertTrue(
                        result.isAccountNonLocked()),

                () -> assertTrue(
                        result.isCredentialsNonExpired())
        );
    }

    @Test
    void test25_loadUserByUsername_shouldRejectInactiveEmployee() {

        user.setRole("EMPLOYEE");

        employee.setActive(false);

        mockExistingUser();

        mockExistingEmployee();

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService
                        .loadUserByUsername(EMAIL));
    }
}