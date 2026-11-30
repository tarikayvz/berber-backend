
package com.berberapp.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.User;
import com.berberapp.entity.Employee;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.EmployeeRepository;

@Service
public class CustomUserDetailsService
        implements UserDetailsService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String EMPLOYEE_ROLE = "EMPLOYEE";

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final UserRepository userRepository;

    private final EmployeeRepository employeeRepository;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public CustomUserDetailsService(
            UserRepository userRepository,
            EmployeeRepository employeeRepository) {

        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
    }

    // ==========================================
    // LOAD USER BY EMAIL
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        User user = loadActiveUser(email);

        return org.springframework.security.core.userdetails.User
                .builder()
                .username(user.getEmail())
                .password(user.getPassword())
                .roles(user.getRole())
                .disabled(false)
                .accountExpired(false)
                .accountLocked(false)
                .credentialsExpired(false)
                .build();
    }

    // ==========================================
    // LOAD ACTIVE USER
    // ==========================================

    @Transactional(
            readOnly = true,
            noRollbackFor = UsernameNotFoundException.class
    )
    public User loadActiveUser(String email) {

        if (email == null || email.isBlank()) {

            throw new UsernameNotFoundException(
                    "Kullanici bulunamadi");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Kullanici bulunamadi"));

        // Kullanici hesabi aktif olmali.
        if (!user.isActive()) {

            throw new UsernameNotFoundException(
                    "Kullanici hesabi aktif degil");
        }

        // Kullanici rolu gecerli olmali.
        validateUserRole(user);

        // EMPLOYEE rolune ozel kontroller.
        if (EMPLOYEE_ROLE.equals(user.getRole())) {

            validateEmployeeAccount(user);
        }

        return user;
    }

    // ==========================================
    // VALIDATE USER ROLE
    // ==========================================

    private void validateUserRole(User user) {

        String role = user.getRole();

        if (!"ADMIN".equals(role)
                && !"CUSTOMER".equals(role)
                && !"BARBER_OWNER".equals(role)
                && !EMPLOYEE_ROLE.equals(role)) {

            throw new UsernameNotFoundException(
                    "Kullanici rolu gecersiz");
        }
    }

    // ==========================================
    // VALIDATE EMPLOYEE ACCOUNT
    // ==========================================

    private void validateEmployeeAccount(User user) {

        Employee employee = employeeRepository
                .findByUserId(user.getId())
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Calisan kaydi bulunamadi"));

        if (!employee.isActive()) {

            throw new UsernameNotFoundException(
                    "Calisan aktif durumda degil");
        }
    }
}
