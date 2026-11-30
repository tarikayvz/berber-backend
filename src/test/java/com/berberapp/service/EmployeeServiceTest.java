
package com.berberapp.service;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.mockito.InOrder;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.berberapp.dto.EmployeeRequest;
import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ForbiddenException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import com.berberapp.dto.EmployeeResponse;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private BarberShopRepository barberShopRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AppointmentRepository appointmentRepository;
    
    @Mock
    private EntityManager entityManager;

    @Mock
    private EmployeeNotificationService employeeNotificationService;
    
    @Mock
    private SessionRevocationService sessionRevocationService;

    @InjectMocks
    private EmployeeService employeeService;

    private User owner;

    private BarberShop shop;

    private Employee employee;

    private static final String EMAIL =
        "ahmet@example.com";

    private static final Long OWNER_ID = 1L;

    private static final Long SHOP_ID = 2L;

    private static final Long EMPLOYEE_ID = 2L;

    // ==========================================
    // HER TESTTEN ONCE CALISIR
    // ==========================================

    @BeforeEach
    void setUp() {

        owner = new User();

        ReflectionTestUtils.setField(
            owner, "id", OWNER_ID);

        owner.setName("Ahmet Yilmaz");

        owner.setEmail(EMAIL);

        owner.setRole("BARBER_OWNER");

        shop = new BarberShop();

        ReflectionTestUtils.setField(
            shop, "id", SHOP_ID);

        shop.setName("Elite Barber");

        shop.setOwner(owner);

        employee = new Employee();

        employee.setId(EMPLOYEE_ID);

        employee.setName("Ali Demir");

        employee.setActive(true);

        employee.setBarberShop(shop);
    }

    // ==========================================
    // SAHIPLIK SORGULARINI TAKLIT ET
    // ==========================================

    private void mockOwnedEmployee() {

        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.of(owner));

        when(employeeRepository.findOwnedEmployeeForUpdate(
                EMPLOYEE_ID,
                OWNER_ID))
            .thenReturn(Optional.of(employee));
    }

    // ==========================================
    // TEST 1
    // AKTIF RANDEVUSU OLMAYAN CALISAN
    // PASIFE ALINABILIR
    // ==========================================

    @Test
    void shouldDeactivateEmployeeWithoutAppointments() {

        // Arrange

        mockOwnedEmployee();

        when(appointmentRepository
                .findActiveFutureAppointments(
                    eq(EMPLOYEE_ID),
                    any(LocalDateTime.class),
                    anyList(),
                    eq(AppointmentStatus.IN_PROGRESS)))
            .thenReturn(List.of());

        when(employeeRepository.saveAndFlush(employee))
            .thenReturn(employee);

        // Act

        EmployeeResponse response =
            employeeService.deactivateEmployee(
                EMPLOYEE_ID,
                EMAIL);

        // Assert

        assertFalse(response.isActive());

        assertFalse(employee.isActive());

        verify(employeeRepository)
            .saveAndFlush(employee);
    }

    // ==========================================
    // TEST 2
    // AKTIF RANDEVUSU OLAN CALISAN
    // PASIFE ALINAMAZ
    // ==========================================

    @Test
    void shouldRejectDeactivationWhenAppointmentsExist() {

        // Arrange

        mockOwnedEmployee();

        Appointment appointment = new Appointment();

        appointment.setStatus(
            AppointmentStatus.CONFIRMED);

        when(appointmentRepository
                .findActiveFutureAppointments(
                    eq(EMPLOYEE_ID),
                    any(LocalDateTime.class),
                    anyList(),
                    eq(AppointmentStatus.IN_PROGRESS)))
            .thenReturn(List.of(appointment));

        // Act

        ConflictException exception =
            assertThrows(
                ConflictException.class,
                () -> employeeService.deactivateEmployee(
                    EMPLOYEE_ID,
                    EMAIL)
            );

        // Assert

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatus());

        assertEquals(
            "ACTIVE_APPOINTMENTS_EXIST",
            exception.getCode());

        assertTrue(employee.isActive());

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));
    }

    // ==========================================
    // TEST 3
    // ZATEN PASIF OLAN CALISAN
    // TEKRAR KAYDEDILMEZ
    // ==========================================

    @Test
    void shouldReturnInactiveEmployeeWithoutSaving() {

        // Arrange

        employee.setActive(false);

        mockOwnedEmployee();

        // Act

        EmployeeResponse response =
            employeeService.deactivateEmployee(
                EMPLOYEE_ID,
                EMAIL);

        // Assert

        assertFalse(response.isActive());

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));

        verifyNoInteractions(appointmentRepository);
    }

    // ==========================================
    // TEST 4
    // PASIF CALISAN TEKRAR AKTIF EDILEBILIR
    // ==========================================

    @Test
    void shouldActivateInactiveEmployee() {

        // Arrange

        employee.setActive(false);

        mockOwnedEmployee();

        when(employeeRepository.saveAndFlush(employee))
            .thenReturn(employee);

        // Act

        EmployeeResponse response =
            employeeService.activateEmployee(
                EMPLOYEE_ID,
                EMAIL);

        // Assert

        assertTrue(response.isActive());

        assertTrue(employee.isActive());

        verify(employeeRepository)
            .saveAndFlush(employee);
    }

    // ==========================================
    // TEST 5
    // ZATEN AKTIF OLAN CALISAN
    // TEKRAR KAYDEDILMEZ
    // ==========================================

    @Test
    void shouldReturnActiveEmployeeWithoutSaving() {

        // Arrange

        mockOwnedEmployee();

        // Act

        EmployeeResponse response =
            employeeService.activateEmployee(
                EMPLOYEE_ID,
                EMAIL);

        // Assert

        assertTrue(response.isActive());

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));

        verifyNoInteractions(appointmentRepository);
    }

    // ==========================================
    // TEST 6
    // BASKA ISLETMENIN CALISANINA
    // MUDAHALE EDILEMEZ
    // ==========================================

    @Test
    void shouldRejectEmployeeNotOwnedByUser() {

        // Arrange

        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.of(owner));

        when(employeeRepository.findOwnedEmployeeForUpdate(
                EMPLOYEE_ID,
                OWNER_ID))
            .thenReturn(Optional.empty());

        // Act

        ResourceNotFoundException exception =
            assertThrows(
                ResourceNotFoundException.class,
                () -> employeeService.deactivateEmployee(
                    EMPLOYEE_ID,
                    EMAIL)
            );

        // Assert

        assertEquals(
            HttpStatus.NOT_FOUND,
            exception.getStatus());

        assertEquals(
            "EMPLOYEE_NOT_FOUND",
            exception.getCode());

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));

        verifyNoInteractions(appointmentRepository);
    }

    // ==========================================
    // TEST 7
    // KULLANICI BULUNAMAZSA ISLEM YAPILAMAZ
    // ==========================================

    @Test
    void shouldRejectUnknownUser() {

        // Arrange

        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.empty());

        // Act

        UnauthorizedException exception =
            assertThrows(
                UnauthorizedException.class,
                () -> employeeService.deactivateEmployee(
                    EMPLOYEE_ID,
                    EMAIL)
            );

        // Assert

        assertEquals(
            HttpStatus.UNAUTHORIZED,
            exception.getStatus());

        assertEquals(
            "USER_NOT_FOUND",
            exception.getCode());

        verifyNoInteractions(employeeRepository);

        verifyNoInteractions(appointmentRepository);
    }
    // ==========================================
    // HELPER: PROFILE REQUEST
    // ==========================================

    private EmployeeRequest profileRequest() {

        EmployeeRequest request = new EmployeeRequest();

        request.setName(employee.getName());
        request.setPhone(employee.getPhone());
        request.setSpecialization(
            employee.getSpecialization());
        request.setDescription(
            employee.getDescription());

        return request;
    }

    private void prepareProfile() {

        employee.setName("Ali Demir");
        employee.setPhone("05551112233");
        employee.setSpecialization("Sac Kesimi");
        employee.setDescription("Deneyimli berber");
    }

    private void mockProfileUpdate() {

        mockOwnedEmployee();

        when(employeeRepository.saveAndFlush(employee))
            .thenReturn(employee);
    }

    private EmployeeResponse updateProfile(
            EmployeeRequest request) {

        return employeeService.updateEmployee(
            EMPLOYEE_ID,
            request,
            EMAIL);
    }

    private User createLinkedAccount() {

        User account = new User();

        ReflectionTestUtils.setField(
            account, "id", 20L);

        account.setName(employee.getName());
        account.setPhone(employee.getPhone());
        account.setEmail("ali@example.com");
        account.setRole("EMPLOYEE");
        account.setActive(true);

        employee.setUser(account);

        when(userRepository.findByIdForUpdate(20L))
            .thenReturn(Optional.of(account));

        return account;
    }

    // ==========================================
    // TEST 8-11
    // EACH PROFILE FIELD CHANGE
    // ==========================================

    @ParameterizedTest
    @ValueSource(strings = {
        "name",
        "phone",
        "specialization",
        "description"
    })
    void shouldNotifyWhenProfileFieldChanges(
            String field) {

        prepareProfile();
        mockProfileUpdate();

        EmployeeRequest request = profileRequest();

        switch (field) {

            case "name":
                request.setName("Mehmet Demir");
                break;

            case "phone":
                request.setPhone("05559998877");
                break;

            case "specialization":
                request.setSpecialization("Sakal Kesimi");
                break;

            case "description":
                request.setDescription("Yeni aciklama");
                break;

            default:
                throw new IllegalArgumentException(field);
        }

        updateProfile(request);

        assertEquals(
            request.getName(),
            employee.getName());

        assertEquals(
            request.getPhone(),
            employee.getPhone());

        assertEquals(
            request.getSpecialization(),
            employee.getSpecialization());

        assertEquals(
            request.getDescription(),
            employee.getDescription());

        InOrder order = inOrder(
            employeeRepository,
            employeeNotificationService);

        order.verify(employeeRepository)
            .saveAndFlush(employee);

        order.verify(employeeNotificationService)
            .notifyProfileUpdated(employee);

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 12
    // MULTIPLE FIELD CHANGES
    // ==========================================

    @Test
    void shouldNotifyOnceWhenMultipleFieldsChange() {

        prepareProfile();
        mockProfileUpdate();

        EmployeeRequest request = profileRequest();

        request.setName("Mehmet Yilmaz");
        request.setPhone("05559998877");
        request.setSpecialization("Sac ve Sakal");
        request.setDescription("Yeni profil");

        updateProfile(request);

        verify(employeeNotificationService, times(1))
            .notifyProfileUpdated(employee);

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 13
    // UNCHANGED PROFILE
    // ==========================================

    @Test
    void shouldNotNotifyWhenProfileIsUnchanged() {

        prepareProfile();
        mockProfileUpdate();

        updateProfile(profileRequest());

        verify(employeeRepository)
            .saveAndFlush(employee);

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 14
    // WHITESPACE ONLY
    // ==========================================

    @Test
    void shouldNotNotifyWhenOnlyWhitespaceChanges() {

        prepareProfile();
        mockProfileUpdate();

        EmployeeRequest request = profileRequest();

        request.setName("   Ali Demir   ");
        request.setPhone("  05551112233  ");
        request.setSpecialization("  Sac Kesimi  ");
        request.setDescription("  Deneyimli berber  ");

        updateProfile(request);

        assertEquals(
            "Ali Demir",
            employee.getName());

        assertEquals(
            "05551112233",
            employee.getPhone());

        assertEquals(
            "Sac Kesimi",
            employee.getSpecialization());

        assertEquals(
            "Deneyimli berber",
            employee.getDescription());

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 15-17
    // OPTIONAL FIELD REMOVAL
    // ==========================================

    @ParameterizedTest
    @ValueSource(strings = {
        "phone",
        "specialization",
        "description"
    })
    void shouldNotifyWhenOptionalFieldBecomesNull(
            String field) {

        prepareProfile();
        mockProfileUpdate();

        EmployeeRequest request = profileRequest();

        switch (field) {

            case "phone":
                request.setPhone(null);
                break;

            case "specialization":
                request.setSpecialization(null);
                break;

            case "description":
                request.setDescription(null);
                break;

            default:
                throw new IllegalArgumentException(field);
        }

        updateProfile(request);

        assertEquals(
            request.getPhone(),
            employee.getPhone());

        assertEquals(
            request.getSpecialization(),
            employee.getSpecialization());

        assertEquals(
            request.getDescription(),
            employee.getDescription());

        verify(employeeNotificationService)
            .notifyProfileUpdated(employee);

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 18
    // NULL OPTIONAL FIELDS UNCHANGED
    // ==========================================

    @Test
    void shouldNotNotifyWhenNullFieldsAreUnchanged() {

        mockProfileUpdate();

        employee.setPhone(null);
        employee.setSpecialization(null);
        employee.setDescription(null);

        updateProfile(profileRequest());

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 19
    // LINKED ACCOUNT SYNCHRONIZATION
    // ==========================================

    @Test
    void shouldSynchronizeLinkedAccountBeforeNotification() {

        prepareProfile();
        mockProfileUpdate();

        User account = createLinkedAccount();

        long oldTokenVersion =
            account.getTokenVersion();

        when(userRepository.saveAndFlush(account))
            .thenReturn(account);

        EmployeeRequest request = profileRequest();

        request.setName("Mehmet Demir");
        request.setPhone("05559998877");

        updateProfile(request);

        assertEquals(
            "Mehmet Demir",
            account.getName());

        assertEquals(
            "05559998877",
            account.getPhone());

        assertEquals(
            "ali@example.com",
            account.getEmail());

        assertEquals(
            "EMPLOYEE",
            account.getRole());

        assertEquals(
            oldTokenVersion,
            account.getTokenVersion());

        InOrder order = inOrder(
            employeeRepository,
            userRepository,
            entityManager,
            employeeNotificationService);

        order.verify(employeeRepository)
            .findOwnedEmployeeForUpdate(
                EMPLOYEE_ID,
                OWNER_ID);

        order.verify(userRepository)
            .findByIdForUpdate(20L);

        order.verify(entityManager)
            .refresh(
                account,
                LockModeType.PESSIMISTIC_WRITE);

        order.verify(userRepository)
            .saveAndFlush(account);

        order.verify(employeeRepository)
            .saveAndFlush(employee);

        order.verify(employeeNotificationService)
            .notifyProfileUpdated(employee);

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 20
    // UNCHANGED LINKED PROFILE
    // ==========================================

    @Test
    void shouldNotNotifyWhenLinkedProfileIsUnchanged() {

        prepareProfile();
        mockProfileUpdate();

        User account = createLinkedAccount();

        when(userRepository.saveAndFlush(account))
            .thenReturn(account);

        updateProfile(profileRequest());

        verify(userRepository)
            .saveAndFlush(account);

        verify(employeeRepository)
            .saveAndFlush(employee);

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 21
    // EMPLOYEE WITHOUT ACCOUNT
    // ==========================================

    @Test
    void shouldUpdateProfileWithoutLinkedAccount() {

        prepareProfile();
        mockProfileUpdate();

        employee.setUser(null);

        EmployeeRequest request = profileRequest();

        request.setName("Mehmet Demir");

        when(employeeNotificationService
            .notifyProfileUpdated(employee))
            .thenReturn(false);

        updateProfile(request);

        assertEquals(
            "Mehmet Demir",
            employee.getName());

        verify(userRepository, never())
            .findByIdForUpdate(any());

        verifyNoInteractions(entityManager);

        verify(employeeNotificationService)
            .notifyProfileUpdated(employee);
    }

    // ==========================================
    // TEST 22
    // LINKED ACCOUNT NOT FOUND
    // ==========================================

    @Test
    void shouldRejectMissingLinkedAccount() {

        prepareProfile();
        mockOwnedEmployee();

        User account = new User();

        ReflectionTestUtils.setField(
            account, "id", 20L);

        account.setRole("EMPLOYEE");

        employee.setUser(account);

        when(userRepository.findByIdForUpdate(20L))
            .thenReturn(Optional.empty());

        EmployeeRequest request = profileRequest();

        request.setName("Mehmet Demir");

        ResourceNotFoundException exception =
            assertThrows(
                ResourceNotFoundException.class,
                () -> updateProfile(request));

        assertEquals(
            "EMPLOYEE_ACCOUNT_NOT_FOUND",
            exception.getCode());

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 23-25
    // INVALID LINKED ACCOUNT ROLE
    // ==========================================

    @ParameterizedTest
    @ValueSource(strings = {
        "CUSTOMER",
        "ADMIN",
        "BARBER_OWNER"
    })
    void shouldRejectInvalidLinkedAccountRole(
            String role) {

        prepareProfile();
        mockOwnedEmployee();

        User account = createLinkedAccount();

        account.setRole(role);

        EmployeeRequest request = profileRequest();

        request.setName("Mehmet Demir");

        ConflictException exception =
            assertThrows(
                ConflictException.class,
                () -> updateProfile(request));

        assertEquals(
            "INVALID_EMPLOYEE_ACCOUNT_ROLE",
            exception.getCode());

        verify(userRepository, never())
            .saveAndFlush(any(User.class));

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 26
    // UNKNOWN OWNER
    // ==========================================

    @Test
    void shouldNotNotifyWhenUpdateOwnerDoesNotExist() {

        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.empty());

        EmployeeRequest request = profileRequest();

        UnauthorizedException exception =
            assertThrows(
                UnauthorizedException.class,
                () -> updateProfile(request));

        assertEquals(
            "USER_NOT_FOUND",
            exception.getCode());

        verifyNoInteractions(
            employeeRepository,
            employeeNotificationService);
    }

    // ==========================================
    // TEST 27-29
    // INVALID OWNER ROLE
    // ==========================================

    @ParameterizedTest
    @ValueSource(strings = {
        "CUSTOMER",
        "EMPLOYEE",
        "ADMIN"
    })
    void shouldNotNotifyWhenUpdateOwnerRoleIsInvalid(
            String role) {

        owner.setRole(role);

        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.of(owner));

        EmployeeRequest request = profileRequest();

        ForbiddenException exception =
            assertThrows(
                ForbiddenException.class,
                () -> updateProfile(request));

        assertEquals(
            "OWNER_ROLE_REQUIRED",
            exception.getCode());

        verifyNoInteractions(
            employeeRepository,
            employeeNotificationService);
    }

    // ==========================================
    // TEST 30
    // ANOTHER OWNER'S EMPLOYEE
    // ==========================================

    @Test
    void shouldNotNotifyWhenUpdatingUnownedEmployee() {

        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.of(owner));

        when(employeeRepository
            .findOwnedEmployeeForUpdate(
                EMPLOYEE_ID,
                OWNER_ID))
            .thenReturn(Optional.empty());

        EmployeeRequest request = profileRequest();

        ResourceNotFoundException exception =
            assertThrows(
                ResourceNotFoundException.class,
                () -> updateProfile(request));

        assertEquals(
            "EMPLOYEE_NOT_FOUND",
            exception.getCode());

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 31
    // NULL REQUEST
    // ==========================================

    @Test
    void shouldNotNotifyWhenUpdateRequestIsNull() {

        mockOwnedEmployee();

        assertThrows(
            BadRequestException.class,
            () -> updateProfile(null));

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 32-34
    // INVALID NAME
    // ==========================================

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        " ",
        "     "
    })
    void shouldNotNotifyWhenNameIsInvalid(
            String name) {

        mockOwnedEmployee();

        EmployeeRequest request = profileRequest();

        request.setName(name);

        assertThrows(
            BadRequestException.class,
            () -> updateProfile(request));

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 35
    // NULL NAME
    // ==========================================

    @Test
    void shouldNotNotifyWhenNameIsNull() {

        mockOwnedEmployee();

        EmployeeRequest request = profileRequest();

        request.setName(null);

        assertThrows(
            BadRequestException.class,
            () -> updateProfile(request));

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 36-39
    // MAXIMUM FIELD LENGTHS
    // ==========================================

    @ParameterizedTest
    @ValueSource(strings = {
        "name",
        "phone",
        "specialization",
        "description"
    })
    void shouldNotNotifyWhenFieldLengthIsInvalid(
            String field) {

        prepareProfile();
        mockOwnedEmployee();

        EmployeeRequest request = profileRequest();

        switch (field) {

            case "name":
                request.setName("A".repeat(256));
                break;

            case "phone":
                request.setPhone("1".repeat(31));
                break;

            case "specialization":
                request.setSpecialization(
                    "A".repeat(256));
                break;

            case "description":
                request.setDescription(
                    "A".repeat(1001));
                break;

            default:
                throw new IllegalArgumentException(field);
        }

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> updateProfile(request));

        assertEquals(
            "INVALID_FIELD_LENGTH",
            exception.getCode());

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 40
    // EMPLOYEE SAVE FAILURE
    // ==========================================

    @Test
    void shouldNotNotifyWhenEmployeeSaveFails() {

        prepareProfile();
        mockOwnedEmployee();

        RuntimeException expected =
            new RuntimeException("Database error");

        when(employeeRepository.saveAndFlush(employee))
            .thenThrow(expected);

        EmployeeRequest request = profileRequest();

        request.setName("Mehmet Demir");

        RuntimeException actual =
            assertThrows(
                RuntimeException.class,
                () -> updateProfile(request));

        assertSame(expected, actual);

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 41
    // ACCOUNT SAVE FAILURE
    // ==========================================

    @Test
    void shouldNotNotifyWhenLinkedAccountSaveFails() {

        prepareProfile();
        mockOwnedEmployee();

        User account = createLinkedAccount();

        RuntimeException expected =
            new RuntimeException("Account save error");

        when(userRepository.saveAndFlush(account))
            .thenThrow(expected);

        EmployeeRequest request = profileRequest();

        request.setName("Mehmet Demir");

        RuntimeException actual =
            assertThrows(
                RuntimeException.class,
                () -> updateProfile(request));

        assertSame(expected, actual);

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 42
    // NOTIFICATION FAILURE
    // ==========================================

    @Test
    void shouldPropagateProfileNotificationFailure() {

        prepareProfile();
        mockProfileUpdate();

        RuntimeException expected =
            new RuntimeException("Notification error");

        when(employeeNotificationService
            .notifyProfileUpdated(employee))
            .thenThrow(expected);

        EmployeeRequest request = profileRequest();

        request.setName("Mehmet Demir");

        RuntimeException actual =
            assertThrows(
                RuntimeException.class,
                () -> updateProfile(request));

        assertSame(expected, actual);

        InOrder order = inOrder(
            employeeRepository,
            employeeNotificationService);

        order.verify(employeeRepository)
            .saveAndFlush(employee);

        order.verify(employeeNotificationService)
            .notifyProfileUpdated(employee);
    }

    // ==========================================
    // TEST 43
    // ACTIVATION DOES NOT NOTIFY
    // ==========================================

    @Test
    void shouldNotSendProfileNotificationOnActivation() {

        employee.setActive(false);

        mockOwnedEmployee();

        when(employeeRepository.saveAndFlush(employee))
            .thenReturn(employee);

        employeeService.activateEmployee(
            EMPLOYEE_ID,
            EMAIL);

        assertTrue(employee.isActive());

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 44
    // DEACTIVATION DOES NOT NOTIFY
    // ==========================================

    @Test
    void shouldNotSendProfileNotificationOnDeactivation() {

        mockOwnedEmployee();

        when(appointmentRepository
            .findActiveFutureAppointments(
                eq(EMPLOYEE_ID),
                any(LocalDateTime.class),
                anyList(),
                eq(AppointmentStatus.IN_PROGRESS)))
            .thenReturn(List.of());

        when(employeeRepository.saveAndFlush(employee))
            .thenReturn(employee);

        employeeService.deactivateEmployee(
            EMPLOYEE_ID,
            EMAIL);

        assertFalse(employee.isActive());

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 45
    // TOKEN INVALIDATION ON DEACTIVATION
    // ==========================================

    @Test
    void shouldInvalidateLinkedAccountTokensOnDeactivation() {

        mockOwnedEmployee();

        User account = createLinkedAccount();

        long oldVersion = account.getTokenVersion();

        doAnswer(invocation -> {
            account.incrementTokenVersion();
            return null;
        }).when(sessionRevocationService).revokeAfterAccountDisabled(account);

        when(appointmentRepository
            .findActiveFutureAppointments(
                eq(EMPLOYEE_ID),
                any(LocalDateTime.class),
                anyList(),
                eq(AppointmentStatus.IN_PROGRESS)))
            .thenReturn(List.of());

        when(employeeRepository.saveAndFlush(employee))
            .thenReturn(employee);

        employeeService.deactivateEmployee(
            EMPLOYEE_ID,
            EMAIL);

        assertFalse(employee.isActive());

        assertTrue(account.isActive());

        assertEquals(
            oldVersion + 1,
            account.getTokenVersion());

        verify(sessionRevocationService, times(1))
            .revokeAfterAccountDisabled(account);
        verifyNoMoreInteractions(sessionRevocationService);

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 46
    // ACTIVATION INVALIDATES OLD TOKENS
    // ==========================================

    @Test
    void shouldInvalidateLinkedAccountTokensOnActivation() {

        employee.setActive(false);
        mockOwnedEmployee();
        User account = createLinkedAccount();
        account.setActive(false);
        long oldVersion = account.getTokenVersion();

        doAnswer(invocation -> {
            assertFalse(employee.isActive());
            account.incrementTokenVersion();
            return null;
        }).when(sessionRevocationService)
            .revokeBeforeAccountActivation(account);

        when(employeeRepository.saveAndFlush(employee))
            .thenReturn(employee);

        employeeService.activateEmployee(EMPLOYEE_ID, EMAIL);

        assertTrue(employee.isActive());
        assertFalse(account.isActive());
        assertEquals(oldVersion + 1, account.getTokenVersion());
        verify(sessionRevocationService, times(1))
            .revokeBeforeAccountActivation(account);
        verify(userRepository).saveAndFlush(account);
        verifyNoMoreInteractions(sessionRevocationService);
        verifyNoInteractions(employeeNotificationService);
    }

    // ==========================================
    // TEST 47
    // REPEATED PROFILE UPDATE
    // ==========================================

    @Test
    void shouldNotifyOnlyOnceForRepeatedIdenticalUpdate() {

        prepareProfile();
        mockProfileUpdate();

        EmployeeRequest request = profileRequest();

        request.setName("Mehmet Demir");

        updateProfile(request);
        updateProfile(request);

        verify(employeeRepository, times(2))
            .saveAndFlush(employee);

        verify(employeeNotificationService, times(1))
            .notifyProfileUpdated(employee);

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 48
    // SEPARATE PROFILE CHANGES
    // ==========================================

    @Test
    void shouldNotifyForEachActualProfileChange() {

        prepareProfile();
        mockProfileUpdate();

        EmployeeRequest firstRequest = profileRequest();

        firstRequest.setName("Mehmet Demir");

        updateProfile(firstRequest);

        EmployeeRequest secondRequest = profileRequest();

        secondRequest.setName("Ahmet Demir");

        updateProfile(secondRequest);

        verify(employeeNotificationService, times(2))
            .notifyProfileUpdated(employee);
    }

    // ==========================================
    // TEST 49
    // PROFILE RESTORED TO ORIGINAL VALUE
    // ==========================================

    @Test
    void shouldNotifyWhenProfileReturnsToOriginalValue() {

        prepareProfile();
        mockProfileUpdate();

        EmployeeRequest firstRequest = profileRequest();

        firstRequest.setName("Mehmet Demir");

        updateProfile(firstRequest);

        EmployeeRequest secondRequest = profileRequest();

        secondRequest.setName("Ali Demir");

        updateProfile(secondRequest);

        assertEquals(
            "Ali Demir",
            employee.getName());

        verify(employeeNotificationService, times(2))
            .notifyProfileUpdated(employee);
    }

    // ==========================================
    // TEST 50
    // CREATE EMPLOYEE DOES NOT NOTIFY
    // ==========================================

    @Test
    void shouldNotSendProfileNotificationOnCreation() {

        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.of(owner));

        when(barberShopRepository
            .findByIdAndOwnerId(
                SHOP_ID,
                OWNER_ID))
            .thenReturn(Optional.of(shop));

        when(employeeRepository.saveAndFlush(
                any(Employee.class)))
            .thenAnswer(invocation ->
                invocation.getArgument(0));

        EmployeeRequest request = new EmployeeRequest();

        request.setName("Yeni Calisan");
        request.setPhone("05551112233");
        request.setSpecialization("Sac Kesimi");
        request.setDescription("Yeni profil");

        employeeService.createEmployee(
            SHOP_ID,
            request,
            EMAIL);

        verify(employeeRepository)
            .saveAndFlush(any(Employee.class));

        verifyNoInteractions(
            employeeNotificationService);
    }
}
