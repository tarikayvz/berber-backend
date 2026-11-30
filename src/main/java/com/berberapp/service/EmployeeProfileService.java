package com.berberapp.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.EmployeeProfileResponse;
import com.berberapp.dto.EmployeeProfileUpdateRequest;
import com.berberapp.dto.EmployeeShopResponse;

import com.berberapp.entity.Employee;
import com.berberapp.entity.User;

import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.UnauthorizedException;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

@Service
public class EmployeeProfileService {

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final EntityManager entityManager;

    public EmployeeProfileService(
            EmployeeRepository employeeRepository,
            UserRepository userRepository,
            EntityManager entityManager) {

        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.entityManager = entityManager;
    }

    // ==========================================
    // GET MY PROFILE
    // ==========================================

    @Transactional(readOnly = true)
    public EmployeeProfileResponse getMyProfile(
            String email) {

        Employee employee = getCurrentEmployee(email);

        return new EmployeeProfileResponse(employee);
    }

    // ==========================================
    // GET MY SHOP
    // ==========================================

    @Transactional(readOnly = true)
    public EmployeeShopResponse getMyShop(
            String email) {

        Employee employee = getCurrentEmployee(email);

        return new EmployeeShopResponse(
                employee.getBarberShop());
    }

    // ==========================================
    // UPDATE MY PROFILE
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EmployeeProfileResponse updateMyProfile(
            EmployeeProfileUpdateRequest request,
            String email) {

        validateUpdateRequest(request);

        User currentUser = getCurrentUser(email);

        // Lock order: Employee -> User

        Employee employee = employeeRepository
                .findByUserIdForUpdate(currentUser.getId())
                .orElseThrow(() -> new ForbiddenException(
                        "EMPLOYEE_ACCOUNT_NOT_LINKED",
                        "Calisan hesabi bulunamadi"));

        entityManager.refresh(
                employee,
                LockModeType.PESSIMISTIC_WRITE);

        if (!employee.isActive()) {

            throw new ForbiddenException(
                    "EMPLOYEE_INACTIVE",
                    "Calisan kaydi aktif degil");
        }

        User lockedUser = userRepository
                .findByIdForUpdate(currentUser.getId())
                .orElseThrow(() -> new UnauthorizedException(
                        "USER_NOT_FOUND",
                        "Kullanici bulunamadi"));

        entityManager.refresh(
                lockedUser,
                LockModeType.PESSIMISTIC_WRITE);

        validateEmployeeAccount(lockedUser);

        if (employee.getUser() == null
                || !employee.getUser().getId()
                        .equals(lockedUser.getId())) {

            throw new ForbiddenException(
                    "EMPLOYEE_ACCOUNT_MISMATCH",
                    "Calisan hesap eslesmesi gecersiz");
        }

        // Update name

        if (request.getName() != null) {

            String name = request.getName().strip();

            employee.setName(name);
            lockedUser.setName(name);
        }

        // Update phone

        if (request.getPhone() != null) {

            String phone = request.getPhone().strip();

            employee.setPhone(phone);
            lockedUser.setPhone(phone);
        }

        // Save both entities in the same transaction

        User savedUser = userRepository
                .saveAndFlush(lockedUser);

        employee.setUser(savedUser);

        Employee savedEmployee = employeeRepository
                .saveAndFlush(employee);

        return new EmployeeProfileResponse(savedEmployee);
    }

    // ==========================================
    // CURRENT USER
    // ==========================================

    private User getCurrentUser(String email) {

        if (email == null || email.isBlank()) {

            throw new UnauthorizedException(
                    "USER_NOT_FOUND",
                    "Kullanici bulunamadi");
        }

        User user = userRepository
                .findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException(
                        "USER_NOT_FOUND",
                        "Kullanici bulunamadi"));

        validateEmployeeAccount(user);

        return user;
    }

    // ==========================================
    // CURRENT EMPLOYEE
    // ==========================================

    private Employee getCurrentEmployee(String email) {

        User user = getCurrentUser(email);

        Employee employee = employeeRepository
                .findByUserId(user.getId())
                .orElseThrow(() -> new ForbiddenException(
                        "EMPLOYEE_ACCOUNT_NOT_LINKED",
                        "Calisan hesabi bulunamadi"));

        if (!employee.isActive()) {

            throw new ForbiddenException(
                    "EMPLOYEE_INACTIVE",
                    "Calisan kaydi aktif degil");
        }

        return employee;
    }

    // ==========================================
    // ACCOUNT VALIDATION
    // ==========================================

    private void validateEmployeeAccount(User user) {

        if (!user.isActive()) {

            throw new ForbiddenException(
                    "ACCOUNT_INACTIVE",
                    "Kullanici hesabi aktif degil");
        }

        if (!"EMPLOYEE".equals(user.getRole())) {

            throw new ForbiddenException(
                    "EMPLOYEE_ROLE_REQUIRED",
                    "Bu islem icin calisan rolu gereklidir");
        }

        if (user.isPasswordChangeRequired()) {

            throw new ForbiddenException(
                    "PASSWORD_CHANGE_REQUIRED",
                    "Once sifrenizi degistirmelisiniz");
        }
    }

    // ==========================================
    // REQUEST VALIDATION
    // ==========================================

    private void validateUpdateRequest(
            EmployeeProfileUpdateRequest request) {

        if (request == null) {

            throw new BadRequestException(
                    "INVALID_REQUEST",
                    "Gecersiz profil guncelleme istegi");
        }

        String name = request.getName();
        String phone = request.getPhone();

        if (name == null && phone == null) {

            throw new BadRequestException(
                    "NO_PROFILE_FIELDS_PROVIDED",
                    "Guncellenecek en az bir alan gonderilmelidir");
        }

        if (name != null) {

            if (name.isBlank()) {

                throw new BadRequestException(
                        "NAME_REQUIRED",
                        "Ad soyad bos olamaz");
            }

            if (name.length() > 255) {

                throw new BadRequestException(
                        "INVALID_NAME",
                        "Ad soyad en fazla 255 karakter olabilir");
            }
        }

        if (phone != null) {

            if (phone.isBlank()) {

                throw new BadRequestException(
                        "PHONE_REQUIRED",
                        "Telefon bos olamaz");
            }

            if (phone.length() > 30) {

                throw new BadRequestException(
                        "INVALID_PHONE",
                        "Telefon en fazla 30 karakter olabilir");
            }
        }
    }
}