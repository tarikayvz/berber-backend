package com.berberapp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import com.berberapp.dto.EmployeeRequest;
import com.berberapp.dto.EmployeeResponse;

import com.berberapp.entity.Employee;
import com.berberapp.entity.User;
import com.berberapp.entity.BarberShop;

import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.UserRepository;
import com.berberapp.repository.AppointmentRepository;

import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class EmployeeProfileSynchronizationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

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

    // ==========================================
    // TEST DATA
    // ==========================================

    private User owner;

    private User account;

    private Employee employee;

    private BarberShop shop;

    private static final String OWNER_EMAIL =
        "owner@example.com";

    private static final String EMPLOYEE_EMAIL =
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

        owner = new User();

        ReflectionTestUtils.setField(
            owner, "id", 1L);

        owner.setName("Isletme Sahibi");
        owner.setEmail(OWNER_EMAIL);
        owner.setRole("BARBER_OWNER");
        owner.setActive(true);

        account = new User();

        ReflectionTestUtils.setField(
            account, "id", 2L);

        account.setName(ORIGINAL_NAME);
        account.setEmail(EMPLOYEE_EMAIL);
        account.setPhone(ORIGINAL_PHONE);
        account.setPassword(PASSWORD_HASH);
        account.setRole("EMPLOYEE");
        account.setActive(true);
        account.setPasswordChangeRequired(false);

        shop = new BarberShop();

        ReflectionTestUtils.setField(
            shop, "id", 10L);

        shop.setName("Elite Premium Barber");
        shop.setOwner(owner);

        employee = new Employee();

        ReflectionTestUtils.setField(
            employee, "id", 20L);

        employee.setName(ORIGINAL_NAME);
        employee.setPhone(ORIGINAL_PHONE);
        employee.setSpecialization("Sac Kesimi");
        employee.setDescription("Test calisani");
        employee.setActive(true);
        employee.setBarberShop(shop);
        employee.setUser(account);
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private EmployeeRequest createRequest(
            String name,
            String phone) {

        EmployeeRequest request =
            new EmployeeRequest();

        request.setName(name);
        request.setPhone(phone);
        request.setSpecialization("Sac Kesimi");
        request.setDescription("Test calisani");

        return request;
    }

    private void mockOwner() {

        when(userRepository.findByEmail(OWNER_EMAIL))
            .thenReturn(Optional.of(owner));
    }

    private void mockOwnedEmployee() {

        mockOwner();

        when(employeeRepository
                .findOwnedEmployeeForUpdate(20L, 1L))
            .thenReturn(Optional.of(employee));
    }

    private void mockLinkedAccount() {

        mockOwnedEmployee();

        when(userRepository.findByIdForUpdate(2L))
            .thenReturn(Optional.of(account));
    }

    private void mockSuccessfulUpdate() {

        mockLinkedAccount();

        when(userRepository.saveAndFlush(account))
            .thenReturn(account);

        when(employeeRepository.saveAndFlush(employee))
            .thenReturn(employee);
    }

    // ==========================================
    // TEST 1
    // BAGLI HESABI OLMAYAN CALISAN
    // ==========================================

    @Test
    void shouldUpdateEmployeeWithoutLinkedAccount() {

        employee.setUser(null);

        mockOwnedEmployee();

        when(employeeRepository.saveAndFlush(employee))
            .thenReturn(employee);

        EmployeeRequest request =
            createRequest(
                "Ali Demir",
                "05559998877");

        EmployeeResponse response =
            employeeService.updateEmployee(
                20L, request, OWNER_EMAIL);

        assertEquals(
            "Ali Demir",
            response.getName());

        assertEquals(
            "05559998877",
            response.getPhone());

        assertNull(employee.getUser());

        verify(userRepository, never())
            .findByIdForUpdate(anyLong());

        verify(userRepository, never())
            .saveAndFlush(any(User.class));

        verify(employeeRepository)
            .saveAndFlush(employee);

        verifyNoInteractions(entityManager);
    }

    // ==========================================
    // TEST 2
    // AD SOYAD SENKRONIZASYONU
    // ==========================================

    @Test
    void shouldSynchronizeEmployeeName() {

        mockSuccessfulUpdate();

        EmployeeRequest request =
            createRequest(
                "Ali Demir",
                ORIGINAL_PHONE);

        EmployeeResponse response =
            employeeService.updateEmployee(
                20L, request, OWNER_EMAIL);

        assertEquals(
            "Ali Demir",
            response.getName());

        assertEquals(
            "Ali Demir",
            employee.getName());

        assertEquals(
            "Ali Demir",
            account.getName());

        verify(userRepository)
            .saveAndFlush(account);
    }

    // ==========================================
    // TEST 3
    // TELEFON SENKRONIZASYONU
    // ==========================================

    @Test
    void shouldSynchronizeEmployeePhone() {

        mockSuccessfulUpdate();

        EmployeeRequest request =
            createRequest(
                ORIGINAL_NAME,
                "05559998877");

        employeeService.updateEmployee(
            20L, request, OWNER_EMAIL);

        assertEquals(
            "05559998877",
            employee.getPhone());

        assertEquals(
            "05559998877",
            account.getPhone());

        assertEquals(
            ORIGINAL_NAME,
            account.getName());
    }

    // ==========================================
    // TEST 4
    // AD VE TELEFON SENKRONIZASYONU
    // ==========================================

    @Test
    void shouldSynchronizeNameAndPhoneTogether() {

        mockSuccessfulUpdate();

        EmployeeRequest request =
            createRequest(
                "Ali Demir",
                "05558887766");

        EmployeeResponse response =
            employeeService.updateEmployee(
                20L, request, OWNER_EMAIL);

        assertEquals(
            "Ali Demir",
            response.getName());

        assertEquals(
            "05558887766",
            response.getPhone());

        assertEquals(
            employee.getName(),
            account.getName());

        assertEquals(
            employee.getPhone(),
            account.getPhone());

        assertSame(account, employee.getUser());
    }

    // ==========================================
    // TEST 5
    // BOSLUKLARI TEMIZLE
    // ==========================================

    @Test
    void shouldTrimSynchronizedProfileFields() {

        mockSuccessfulUpdate();

        EmployeeRequest request =
            createRequest(
                "   Ali Demir   ",
                "   05558887766   ");

        employeeService.updateEmployee(
            20L, request, OWNER_EMAIL);

        assertEquals(
            "Ali Demir",
            employee.getName());

        assertEquals(
            "Ali Demir",
            account.getName());

        assertEquals(
            "05558887766",
            employee.getPhone());

        assertEquals(
            "05558887766",
            account.getPhone());
    }

    // ==========================================
    // TEST 6
    // JWT TOKEN VERSION KORUMA
    // ==========================================

    @Test
    void shouldPreserveTokenVersion() {

        mockSuccessfulUpdate();

        account.incrementTokenVersion();
        account.incrementTokenVersion();

        long originalTokenVersion =
            account.getTokenVersion();

        EmployeeRequest request =
            createRequest(
                "Yeni Isim",
                "05551112233");

        employeeService.updateEmployee(
            20L, request, OWNER_EMAIL);

        assertEquals(
            originalTokenVersion,
            account.getTokenVersion());
    }

    // ==========================================
    // TEST 7
    // HESAP GUVENLIK BILGILERINI KORU
    // ==========================================

    @Test
    void shouldPreserveAccountSecurityFields() {

        mockSuccessfulUpdate();

        account.setPasswordChangeRequired(true);

        EmployeeRequest request =
            createRequest(
                "Yeni Isim",
                "05551112233");

        employeeService.updateEmployee(
            20L, request, OWNER_EMAIL);

        assertEquals(
            EMPLOYEE_EMAIL,
            account.getEmail());

        assertEquals(
            PASSWORD_HASH,
            account.getPassword());

        assertEquals(
            "EMPLOYEE",
            account.getRole());

        assertTrue(account.isActive());

        assertTrue(employee.isActive());

        assertTrue(
            account.isPasswordChangeRequired());

        assertSame(
            shop,
            employee.getBarberShop());

        assertEquals(2L, account.getId());

        assertEquals(20L, employee.getId());
    }

    // ==========================================
    // TEST 8
    // PASIF HESABI GUNCELLE
    // ==========================================

    @Test
    void shouldSynchronizeInactiveAccount() {

        mockSuccessfulUpdate();

        account.setActive(false);

        EmployeeRequest request =
            createRequest(
                "Ali Demir",
                "05559998877");

        employeeService.updateEmployee(
            20L, request, OWNER_EMAIL);

        assertEquals(
            "Ali Demir",
            account.getName());

        assertEquals(
            "05559998877",
            account.getPhone());

        assertFalse(account.isActive());

        assertTrue(employee.isActive());
    }

    // ==========================================
    // TEST 9
    // BAGLI HESAP BULUNAMADI
    // ==========================================

    @Test
    void shouldRejectMissingLinkedAccount() {

        mockOwnedEmployee();

        when(userRepository.findByIdForUpdate(2L))
            .thenReturn(Optional.empty());

        EmployeeRequest request =
            createRequest(
                "Ali Demir",
                "05559998877");

        ResourceNotFoundException exception =
            assertThrows(
                ResourceNotFoundException.class,
                () -> employeeService.updateEmployee(
                    20L, request, OWNER_EMAIL));

        assertEquals(
            "EMPLOYEE_ACCOUNT_NOT_FOUND",
            exception.getCode());

        verify(userRepository, never())
            .saveAndFlush(any(User.class));

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));

        verifyNoInteractions(entityManager);
    }

    // ==========================================
    // TEST 10
    // GECERSIZ HESAP ROLU
    // ==========================================

    @Test
    void shouldRejectInvalidLinkedAccountRole() {

        mockLinkedAccount();

        account.setRole("ADMIN");

        EmployeeRequest request =
            createRequest(
                "Ali Demir",
                "05559998877");

        ConflictException exception =
            assertThrows(
                ConflictException.class,
                () -> employeeService.updateEmployee(
                    20L, request, OWNER_EMAIL));

        assertEquals(
            "INVALID_EMPLOYEE_ACCOUNT_ROLE",
            exception.getCode());

        assertEquals(
            ORIGINAL_NAME,
            account.getName());

        assertEquals(
            ORIGINAL_PHONE,
            account.getPhone());

        verify(userRepository, never())
            .saveAndFlush(any(User.class));

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));
    }

    // ==========================================
    // TEST 11
    // KILITLEME SIRASI
    // ==========================================

    @Test
    void shouldLockEmployeeBeforeUserAccount() {

        mockSuccessfulUpdate();

        EmployeeRequest request =
            createRequest(
                "Ali Demir",
                "05559998877");

        employeeService.updateEmployee(
            20L, request, OWNER_EMAIL);

        var order = inOrder(
            userRepository,
            employeeRepository,
            entityManager);

        order.verify(userRepository)
            .findByEmail(OWNER_EMAIL);

        order.verify(employeeRepository)
            .findOwnedEmployeeForUpdate(20L, 1L);

        order.verify(userRepository)
            .findByIdForUpdate(2L);

        order.verify(entityManager)
            .refresh(
                account,
                LockModeType.PESSIMISTIC_WRITE);

        order.verify(userRepository)
            .saveAndFlush(account);

        order.verify(employeeRepository)
            .saveAndFlush(employee);
    }

    // ==========================================
    // TEST 12
    // BASKA ISLETMENIN CALISANINA ERISIM
    // ==========================================

    @Test
    void shouldRejectEmployeeOwnedByAnotherOwner() {

        mockOwner();

        when(employeeRepository
                .findOwnedEmployeeForUpdate(20L, 1L))
            .thenReturn(Optional.empty());

        EmployeeRequest request =
            createRequest(
                "Ali Demir",
                "05559998877");

        ResourceNotFoundException exception =
            assertThrows(
                ResourceNotFoundException.class,
                () -> employeeService.updateEmployee(
                    20L, request, OWNER_EMAIL));

        assertEquals(
            "EMPLOYEE_NOT_FOUND",
            exception.getCode());

        verify(userRepository, never())
            .findByIdForUpdate(anyLong());

        verify(userRepository, never())
            .saveAndFlush(any(User.class));

        verify(employeeRepository, never())
            .saveAndFlush(any(Employee.class));

        verifyNoInteractions(entityManager);
    }
}