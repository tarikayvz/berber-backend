
package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.User;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;

@Transactional
class EmployeeRepositoryTest
        extends BaseIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BarberShopRepository barberShopRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    private User owner;

    private BarberShop shop;

    // Her testten once calisir

    @BeforeEach
    void setUp() {

        owner = new User();

        owner.setName("Test Owner");
        owner.setEmail("owner@test.com");
        owner.setPassword("test-password");
        owner.setPhone("05551112233");
        owner.setRole("BARBER_OWNER");

        owner = userRepository.saveAndFlush(owner);

        shop = new BarberShop();

        shop.setName("Test Barber");
        shop.setCity("Gumushane");
        shop.setDistrict("Kelkit");
        shop.setAddress("Test Adres");
        shop.setPhone("05554443322");
        shop.setDescription("Test Isletmesi");
        shop.setOwner(owner);

        shop = barberShopRepository.saveAndFlush(shop);
    }

    // Yardimci metot

    private Employee createEmployee(
            String name, boolean active) {

        Employee employee = new Employee();

        employee.setName(name);
        employee.setPhone("05551234567");
        employee.setSpecialization("Sac Kesimi");
        employee.setDescription("Test Calisani");
        employee.setActive(active);
        employee.setBarberShop(shop);

        return employeeRepository.saveAndFlush(employee);
    }

    // Test 1: Calisan kaydetme

    @Test
    void shouldSaveEmployee() {

        Employee employee =
            createEmployee("Mehmet Yilmaz", true);

        assertNotNull(employee.getId());

        assertEquals(
            "Mehmet Yilmaz",
            employee.getName());

        assertTrue(employee.isActive());

        assertEquals(
            shop.getId(),
            employee.getBarberShop().getId());
    }

    // Test 2: Isletmenin calisanlarini listeleme

    @Test
    void shouldFindEmployeesByShopId() {

        createEmployee("Mehmet Yilmaz", true);

        createEmployee("Ali Demir", true);

        List<Employee> employees =
            employeeRepository.findByBarberShopId(
                shop.getId());

        assertEquals(2, employees.size());
    }

    // Test 3: Sadece aktif calisanlari listeleme

    @Test
    void shouldFindOnlyActiveEmployees() {

        createEmployee("Mehmet Yilmaz", true);

        createEmployee("Ali Demir", false);

        List<Employee> employees =
            employeeRepository
                .findByBarberShopIdAndActiveTrue(
                    shop.getId());

        assertEquals(1, employees.size());

        assertEquals(
            "Mehmet Yilmaz",
            employees.get(0).getName());

        assertTrue(employees.get(0).isActive());
    }

    // Test 4: Isletme sahibi kontrolu

    @Test
    void shouldFindEmployeeByOwnerId() {

        Employee employee =
            createEmployee("Mehmet Yilmaz", true);

        Optional<Employee> result =
            employeeRepository
                .findByIdAndBarberShopOwnerId(
                    employee.getId(),
                    owner.getId());

        assertTrue(result.isPresent());

        User otherOwner = new User();

        otherOwner.setName("Other Owner");
        otherOwner.setEmail("other@test.com");
        otherOwner.setPassword("test-password");
        otherOwner.setRole("BARBER_OWNER");
        otherOwner.setPhone("05559998877");

        otherOwner =
            userRepository.saveAndFlush(otherOwner);

        Optional<Employee> unauthorized =
            employeeRepository
                .findByIdAndBarberShopOwnerId(
                    employee.getId(),
                    otherOwner.getId());

        assertTrue(unauthorized.isEmpty());
    }

    // Test 5: Calisan kilitleme sorgusu

    @Test
    void shouldLockOwnedEmployee() {

        Employee employee =
            createEmployee("Mehmet Yilmaz", true);

        Optional<Employee> result =
            employeeRepository
                .findOwnedEmployeeForUpdate(
                    employee.getId(),
                    owner.getId());

        assertTrue(result.isPresent());

        assertEquals(
            employee.getId(),
            result.get().getId());
    }
}
