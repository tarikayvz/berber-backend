package com.berberapp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.springframework.test.util.ReflectionTestUtils;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.berberapp.dto.EmployeeProfileResponse;
import com.berberapp.dto.EmployeeProfileUpdateRequest;
import com.berberapp.dto.EmployeeShopResponse;

import com.berberapp.entity.Employee;
import com.berberapp.entity.User;
import com.berberapp.entity.BarberShop;

import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.UnauthorizedException;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

@ExtendWith(MockitoExtension.class)
class EmployeeProfileServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private EmployeeProfileService employeeProfileService;

    private User user;
    private Employee employee;
    private BarberShop shop;

    private static final String EMAIL =
            "employee@example.com";

    private static final String ORIGINAL_NAME =
            "Mehmet Yilmaz";

    private static final String ORIGINAL_PHONE =
            "05551234567";

    private static final String PASSWORD_HASH =
            "encoded-password";

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        user = new User();

        ReflectionTestUtils.setField(user, "id", 10L);

        user.setName(ORIGINAL_NAME);
        user.setEmail(EMAIL);
        user.setPhone(ORIGINAL_PHONE);
        user.setPassword(PASSWORD_HASH);
        user.setRole("EMPLOYEE");
        user.setActive(true);
        user.setPasswordChangeRequired(false);

        shop = new BarberShop();

        ReflectionTestUtils.setField(shop, "id", 20L);

        shop.setName("Elite Premium Barber");
        shop.setCity("Samsun");
        shop.setDistrict("Atakum");
        shop.setAddress("Test Mahallesi");
        shop.setPhone("05550001122");
        shop.setDescription("Test isletmesi");

        employee = new Employee();

        employee.setId(30L);
        employee.setName(ORIGINAL_NAME);
        employee.setPhone(ORIGINAL_PHONE);
        employee.setSpecialization("Sac Kesimi");
        employee.setDescription("Deneyimli calisan");
        employee.setActive(true);
        employee.setBarberShop(shop);
        employee.setUser(user);
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private void mockCurrentUser() {

        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.of(user));
    }

    private void mockReadEmployee() {

        mockCurrentUser();

        when(employeeRepository.findByUserId(10L))
            .thenReturn(Optional.of(employee));
    }

    private void mockLockedEmployee() {

        mockCurrentUser();

        when(employeeRepository.findByUserIdForUpdate(10L))
            .thenReturn(Optional.of(employee));
    }

    private void mockLockedAccount() {

        mockLockedEmployee();

        when(userRepository.findByIdForUpdate(10L))
            .thenReturn(Optional.of(user));
    }

    private void mockSuccessfulUpdate() {

        mockLockedAccount();

        when(userRepository.saveAndFlush(user))
            .thenReturn(user);

        when(employeeRepository.saveAndFlush(employee))
            .thenReturn(employee);
    }

    private EmployeeProfileUpdateRequest createRequest(
            String name,
            String phone) {

        EmployeeProfileUpdateRequest request =
                new EmployeeProfileUpdateRequest();

        request.setName(name);
        request.setPhone(phone);

        return request;
    }

    // ==========================================
    // PROFILE TESTS
    // ==========================================

    // TEST 1

    @Test
    void shouldReturnEmployeeProfile() {

        mockReadEmployee();

        EmployeeProfileResponse response =
            employeeProfileService.getMyProfile(EMAIL);

        assertNotNull(response);

        assertEquals(30L, response.getEmployeeId());
        assertEquals(10L, response.getUserId());
        assertEquals(ORIGINAL_NAME, response.getName());
        assertEquals(EMAIL, response.getEmail());
        assertEquals(ORIGINAL_PHONE, response.getPhone());
        assertEquals("EMPLOYEE", response.getRole());
    }

    // TEST 2

    @Test
    void shouldReturnEmployeeProfessionalInformation() {

        mockReadEmployee();

        EmployeeProfileResponse response =
            employeeProfileService.getMyProfile(EMAIL);

        assertEquals(
            "Sac Kesimi",
            response.getSpecialization());

        assertEquals(
            "Deneyimli calisan",
            response.getDescription());
    }

    // TEST 3

    @Test
    void shouldReturnEmployeeAccountStatus() {

        mockReadEmployee();

        EmployeeProfileResponse response =
            employeeProfileService.getMyProfile(EMAIL);

        assertTrue(response.isEmployeeActive());

        assertTrue(response.isAccountActive());

        assertFalse(
            response.isPasswordChangeRequired());
    }

    // TEST 4

    @Test
    void shouldReturnEmployeeShopInformationInProfile() {

        mockReadEmployee();

        EmployeeProfileResponse response =
            employeeProfileService.getMyProfile(EMAIL);

        assertEquals(20L, response.getShopId());

        assertEquals(
            "Elite Premium Barber",
            response.getShopName());
    }

    // ==========================================
    // SHOP TESTS
    // ==========================================

    // TEST 5

    @Test
    void shouldReturnEmployeeShop() {

        mockReadEmployee();

        EmployeeShopResponse response =
            employeeProfileService.getMyShop(EMAIL);

        assertNotNull(response);

        assertEquals(20L, response.getShopId());

        assertEquals(
            "Elite Premium Barber",
            response.getName());
    }

    // TEST 6

    @Test
    void shouldReturnShopAddressInformation() {

        mockReadEmployee();

        EmployeeShopResponse response =
            employeeProfileService.getMyShop(EMAIL);

        assertEquals("Samsun", response.getCity());

        assertEquals("Atakum", response.getDistrict());

        assertEquals(
            "Test Mahallesi",
            response.getAddress());
    }

    // TEST 7

    @Test
    void shouldReturnShopContactInformation() {

        mockReadEmployee();

        EmployeeShopResponse response =
            employeeProfileService.getMyShop(EMAIL);

        assertEquals(
            "05550001122",
            response.getPhone());

        assertEquals(
            "Test isletmesi",
            response.getDescription());
    }

    // ==========================================
    // UPDATE TESTS
    // ==========================================

    // TEST 8

    @Test
    void shouldUpdateEmployeeName() {

        mockSuccessfulUpdate();

        EmployeeProfileUpdateRequest request =
            createRequest("Ali Yilmaz", null);

        EmployeeProfileResponse response =
            employeeProfileService.updateMyProfile(
                request, EMAIL);

        assertEquals("Ali Yilmaz", response.getName());

        assertEquals("Ali Yilmaz", employee.getName());

        assertEquals("Ali Yilmaz", user.getName());
    }

    // TEST 9

    @Test
    void shouldUpdateEmployeePhone() {

        mockSuccessfulUpdate();

        EmployeeProfileUpdateRequest request =
            createRequest(null, "05559998877");

        EmployeeProfileResponse response =
            employeeProfileService.updateMyProfile(
                request, EMAIL);

        assertEquals(
            "05559998877",
            response.getPhone());

        assertEquals(
            "05559998877",
            employee.getPhone());

        assertEquals(
            "05559998877",
            user.getPhone());
    }

    // TEST 10

    @Test
    void shouldUpdateNameAndPhoneTogether() {

        mockSuccessfulUpdate();

        EmployeeProfileUpdateRequest request =
            createRequest(
                "Ali Demir",
                "05558887766");

        EmployeeProfileResponse response =
            employeeProfileService.updateMyProfile(
                request, EMAIL);

        assertEquals("Ali Demir", response.getName());

        assertEquals(
            "05558887766",
            response.getPhone());

        assertEquals(employee.getName(), user.getName());

        assertEquals(employee.getPhone(), user.getPhone());
    }

    // TEST 11

    @Test
    void shouldPreservePhoneWhenOnlyNameIsUpdated() {

        mockSuccessfulUpdate();

        EmployeeProfileUpdateRequest request =
            createRequest("Yeni Isim", null);

        employeeProfileService.updateMyProfile(
            request, EMAIL);

        assertEquals(
            ORIGINAL_PHONE,
            employee.getPhone());

        assertEquals(
            ORIGINAL_PHONE,
            user.getPhone());
    }

    // TEST 12

    @Test
    void shouldPreserveNameWhenOnlyPhoneIsUpdated() {

        mockSuccessfulUpdate();

        EmployeeProfileUpdateRequest request =
            createRequest(null, "05551112233");

        employeeProfileService.updateMyProfile(
            request, EMAIL);

        assertEquals(
            ORIGINAL_NAME,
            employee.getName());

        assertEquals(
            ORIGINAL_NAME,
            user.getName());
    }

    // TEST 13

    @Test
    void shouldTrimProfileFields() {

        mockSuccessfulUpdate();

        EmployeeProfileUpdateRequest request =
            createRequest(
                "   Ali Demir   ",
                "   05558887766   ");

        EmployeeProfileResponse response =
            employeeProfileService.updateMyProfile(
                request, EMAIL);

        assertEquals("Ali Demir", response.getName());

        assertEquals(
            "05558887766",
            response.getPhone());

        assertEquals("Ali Demir", user.getName());

        assertEquals(
            "05558887766",
            user.getPhone());
    }

    // TEST 14

    @Test
    void shouldPreserveSensitiveAccountFields() {

        mockSuccessfulUpdate();

        user.incrementTokenVersion();

        long originalTokenVersion =
            user.getTokenVersion();

        EmployeeProfileUpdateRequest request =
            createRequest(
                "Yeni Isim",
                "05551112233");

        employeeProfileService.updateMyProfile(
            request, EMAIL);

        assertEquals(EMAIL, user.getEmail());

        assertEquals("EMPLOYEE", user.getRole());

        assertEquals(PASSWORD_HASH, user.getPassword());

        assertEquals(
            originalTokenVersion,
            user.getTokenVersion());

        assertTrue(user.isActive());

        assertTrue(employee.isActive());

        assertFalse(user.isPasswordChangeRequired());

        assertSame(shop, employee.getBarberShop());

        assertEquals(
            "Sac Kesimi",
            employee.getSpecialization());

        assertEquals(
            "Deneyimli calisan",
            employee.getDescription());
    }

    // TEST 15

    @Test
    void shouldLockAndSaveEntitiesInCorrectOrder() {

        mockSuccessfulUpdate();

        EmployeeProfileUpdateRequest request =
            createRequest(
                "Yeni Isim",
                "05551112233");

        employeeProfileService.updateMyProfile(
            request, EMAIL);

        var inOrder = inOrder(
            employeeRepository,
            userRepository,
            entityManager);

        inOrder.verify(userRepository)
            .findByEmail(EMAIL);

        inOrder.verify(employeeRepository)
            .findByUserIdForUpdate(10L);

        inOrder.verify(entityManager)
            .refresh(
                employee,
                LockModeType.PESSIMISTIC_WRITE);

        inOrder.verify(userRepository)
            .findByIdForUpdate(10L);

        inOrder.verify(entityManager)
            .refresh(
                user,
                LockModeType.PESSIMISTIC_WRITE);

        inOrder.verify(userRepository)
            .saveAndFlush(user);

        inOrder.verify(employeeRepository)
            .saveAndFlush(employee);
    }

    // ==========================================
    // VALIDATION TESTS
    // ==========================================

    // TEST 16

    @Test
    void shouldRejectNullRequest() {

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeProfileService
                    .updateMyProfile(null, EMAIL));

        assertEquals(
            "INVALID_REQUEST",
            exception.getCode());

        verifyNoInteractions(
            employeeRepository,
            userRepository,
            entityManager);
    }

    // TEST 17

    @Test
    void shouldRejectRequestWithoutFields() {

        EmployeeProfileUpdateRequest request =
            createRequest(null, null);

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeProfileService
                    .updateMyProfile(request, EMAIL));

        assertEquals(
            "NO_PROFILE_FIELDS_PROVIDED",
            exception.getCode());

        verifyNoInteractions(
            employeeRepository,
            userRepository,
            entityManager);
    }

    // TEST 18

    @Test
    void shouldRejectEmptyName() {

        EmployeeProfileUpdateRequest request =
            createRequest("", null);

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeProfileService
                    .updateMyProfile(request, EMAIL));

        assertEquals(
            "NAME_REQUIRED",
            exception.getCode());
    }

    // TEST 19

    @Test
    void shouldRejectBlankName() {

        EmployeeProfileUpdateRequest request =
            createRequest("     ", null);

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeProfileService
                    .updateMyProfile(request, EMAIL));

        assertEquals(
            "NAME_REQUIRED",
            exception.getCode());
    }

    // TEST 20

    @Test
    void shouldRejectNameLongerThan255Characters() {

        EmployeeProfileUpdateRequest request =
            createRequest("A".repeat(256), null);

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeProfileService
                    .updateMyProfile(request, EMAIL));

        assertEquals(
            "INVALID_NAME",
            exception.getCode());
    }

    // TEST 21

    @Test
    void shouldRejectBlankPhone() {

        EmployeeProfileUpdateRequest request =
            createRequest(null, "     ");

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeProfileService
                    .updateMyProfile(request, EMAIL));

        assertEquals(
            "PHONE_REQUIRED",
            exception.getCode());
    }

    // TEST 22

    @Test
    void shouldRejectPhoneLongerThan30Characters() {

        EmployeeProfileUpdateRequest request =
            createRequest(null, "1".repeat(31));

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeProfileService
                    .updateMyProfile(request, EMAIL));

        assertEquals(
            "INVALID_PHONE",
            exception.getCode());
    }

    // ==========================================
    // SECURITY TESTS
    // ==========================================

    // TEST 23

    @Test
    void shouldRejectMissingUser() {

        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.empty());

        UnauthorizedException exception =
            assertThrows(
                UnauthorizedException.class,
                () -> employeeProfileService
                    .getMyProfile(EMAIL));

        assertEquals(
            "USER_NOT_FOUND",
            exception.getCode());

        verifyNoInteractions(employeeRepository);
    }

    // TEST 24

    @Test
    void shouldRejectInactiveUser() {

        user.setActive(false);

        mockCurrentUser();

        ForbiddenException exception =
            assertThrows(
                ForbiddenException.class,
                () -> employeeProfileService
                    .getMyProfile(EMAIL));

        assertEquals(
            "ACCOUNT_INACTIVE",
            exception.getCode());

        verifyNoInteractions(employeeRepository);
    }

    // TEST 25

    @Test
    void shouldRejectNonEmployeeRole() {

        user.setRole("CUSTOMER");

        mockCurrentUser();

        ForbiddenException exception =
            assertThrows(
                ForbiddenException.class,
                () -> employeeProfileService
                    .getMyProfile(EMAIL));

        assertEquals(
            "EMPLOYEE_ROLE_REQUIRED",
            exception.getCode());

        verifyNoInteractions(employeeRepository);
    }

    // TEST 26

    @Test
    void shouldRejectRequiredPasswordChange() {

        user.setPasswordChangeRequired(true);

        mockCurrentUser();

        ForbiddenException exception =
            assertThrows(
                ForbiddenException.class,
                () -> employeeProfileService
                    .getMyProfile(EMAIL));

        assertEquals(
            "PASSWORD_CHANGE_REQUIRED",
            exception.getCode());

        verifyNoInteractions(employeeRepository);
    }

    // TEST 27

    @Test
    void shouldRejectUnlinkedEmployeeAccount() {

        mockCurrentUser();

        when(employeeRepository.findByUserId(10L))
            .thenReturn(Optional.empty());

        ForbiddenException exception =
            assertThrows(
                ForbiddenException.class,
                () -> employeeProfileService
                    .getMyProfile(EMAIL));

        assertEquals(
            "EMPLOYEE_ACCOUNT_NOT_LINKED",
            exception.getCode());
    }

    // TEST 28

    @Test
    void shouldRejectInactiveEmployee() {

        employee.setActive(false);

        mockReadEmployee();

        ForbiddenException exception =
            assertThrows(
                ForbiddenException.class,
                () -> employeeProfileService
                    .getMyProfile(EMAIL));

        assertEquals(
            "EMPLOYEE_INACTIVE",
            exception.getCode());
    }

    // TEST 29

 // TEST 29

    @Test
    void shouldRejectUpdateWhenAccountBecomesInactive() {

        mockLockedAccount();

        // Employee refresh islemi normal sekilde tamamlanir.

        doNothing()
            .when(entityManager)
            .refresh(
                employee,
                LockModeType.PESSIMISTIC_WRITE);

        // User refresh islemi sirasinda hesabin
        // pasif hale geldigini simule ediyoruz.

        doAnswer(invocation -> {

            user.setActive(false);

            return null;

        }).when(entityManager)
            .refresh(
                user,
                LockModeType.PESSIMISTIC_WRITE);

        EmployeeProfileUpdateRequest request =
            createRequest("Yeni Isim", null);

        ForbiddenException exception =
            assertThrows(
                ForbiddenException.class,
                () -> employeeProfileService
                    .updateMyProfile(request, EMAIL));

        assertEquals(
            "ACCOUNT_INACTIVE",
            exception.getCode());

        assertEquals(
            ORIGINAL_NAME,
            employee.getName());

        assertEquals(
            ORIGINAL_NAME,
            user.getName());

        assertFalse(user.isActive());

        verify(entityManager)
            .refresh(
                employee,
                LockModeType.PESSIMISTIC_WRITE);

        verify(entityManager)
            .refresh(
                user,
                LockModeType.PESSIMISTIC_WRITE);

        verify(userRepository, never())
            .saveAndFlush(any(User.class));

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));
    }

    // TEST 30

    @Test
    void shouldRejectMismatchedEmployeeAccount() {

        User differentUser = new User();

        ReflectionTestUtils.setField(
            differentUser, "id", 999L);

        employee.setUser(differentUser);

        mockLockedAccount();

        EmployeeProfileUpdateRequest request =
            createRequest("Yeni Isim", null);

        ForbiddenException exception =
            assertThrows(
                ForbiddenException.class,
                () -> employeeProfileService
                    .updateMyProfile(request, EMAIL));

        assertEquals(
            "EMPLOYEE_ACCOUNT_MISMATCH",
            exception.getCode());

        verify(userRepository, never())
            .saveAndFlush(any(User.class));

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));
    }
}