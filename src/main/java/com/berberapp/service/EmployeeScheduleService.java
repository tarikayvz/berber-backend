package com.berberapp.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.EmployeeOwnWorkingHoursResponse;
import com.berberapp.dto.EmployeeOwnServiceResponse;
import com.berberapp.dto.EmployeeOwnLeaveResponse;

import com.berberapp.entity.User;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeWorkingHours;
import com.berberapp.entity.EmployeeServiceAssignment;
import com.berberapp.entity.EmployeeLeave;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.UnauthorizedException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.EmployeeWorkingHoursRepository;
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
import com.berberapp.repository.EmployeeLeaveRepository;

import com.berberapp.security.AuthenticatedUserPrincipal;

@Service
@Transactional(readOnly = true)
public class EmployeeScheduleService {

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private final UserRepository userRepository;

    private final EmployeeRepository employeeRepository;

    private final EmployeeWorkingHoursRepository
            workingHoursRepository;

    private final EmployeeServiceAssignmentRepository
            assignmentRepository;

    private final EmployeeLeaveRepository
            leaveRepository;

    public EmployeeScheduleService(
            UserRepository userRepository,
            EmployeeRepository employeeRepository,
            EmployeeWorkingHoursRepository workingHoursRepository,
            EmployeeServiceAssignmentRepository assignmentRepository,
            EmployeeLeaveRepository leaveRepository) {

        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.workingHoursRepository = workingHoursRepository;
        this.assignmentRepository = assignmentRepository;
        this.leaveRepository = leaveRepository;
    }

    // ==========================================
    // PRINCIPAL VALIDATION
    // ==========================================

    private void validatePrincipal(
            AuthenticatedUserPrincipal principal) {

        if (principal == null
                || principal.getUserId() == null
                || principal.getUserId() <= 0
                || principal.getUsername() == null
                || principal.getUsername().isBlank()
                || principal.getTokenVersion() < 0) {

            throw new UnauthorizedException(
                    "INVALID_AUTHENTICATED_USER",
                    "Kullanici kimligi gecersiz");
        }
    }

    // ==========================================
    // CURRENT EMPLOYEE
    // ==========================================

    private Employee getCurrentEmployee(
            AuthenticatedUserPrincipal principal) {

        validatePrincipal(principal);

        User user = userRepository
                .findById(principal.getUserId())
                .orElseThrow(() ->
                        new UnauthorizedException(
                                "USER_NOT_FOUND",
                                "Kullanici bulunamadi"));

        // Identity validation

        if (!principal.getUserId().equals(user.getId())
                || !principal.getUsername().equals(user.getEmail())) {

            throw new UnauthorizedException(
                    "INVALID_AUTHENTICATED_USER",
                    "Kullanici kimligi gecersiz");
        }

        // Token version validation

        if (principal.getTokenVersion()
                != user.getTokenVersion()) {

            throw new UnauthorizedException(
                    "TOKEN_VERSION_MISMATCH",
                    "Oturum gecersiz. Tekrar giris yapiniz");
        }

        // Account active validation

        if (!user.isActive()) {

            throw new ForbiddenException(
                    "ACCOUNT_INACTIVE",
                    "Kullanici hesabi aktif degil");
        }

        // Employee role validation

        if (!"EMPLOYEE".equals(user.getRole())) {

            throw new ForbiddenException(
                    "EMPLOYEE_ROLE_REQUIRED",
                    "Bu islem icin calisan yetkisi gerekli");
        }

        // Password change validation

        if (user.isPasswordChangeRequired()) {

            throw new ForbiddenException(
                    "PASSWORD_CHANGE_REQUIRED",
                    "Devam etmeden once sifrenizi degistirmelisiniz");
        }

        // Employee account relationship

        Employee employee = employeeRepository
                .findByUserId(user.getId())
                .orElseThrow(() ->
                        new ForbiddenException(
                                "EMPLOYEE_ACCOUNT_NOT_LINKED",
                                "Hesaba bagli calisan bulunamadi"));

        // Employee active validation

        if (!employee.isActive()) {

            throw new ForbiddenException(
                    "EMPLOYEE_INACTIVE",
                    "Calisan aktif degil");
        }

        // Employee account consistency

        if (employee.getUser() == null
                || !user.getId().equals(
                        employee.getUser().getId())) {

            throw new ForbiddenException(
                    "EMPLOYEE_ACCOUNT_MISMATCH",
                    "Calisan hesap bilgileri uyusmuyor");
        }

        return employee;
    }

    // ==========================================
    // ID VALIDATION
    // ==========================================

    private void validateServiceId(Long serviceId) {

        if (serviceId == null || serviceId <= 0) {

            throw new BadRequestException(
                    "INVALID_SERVICE_ID",
                    "Hizmet ID bilgisi gecersiz");
        }
    }

    private void validateLeaveId(Long leaveId) {

        if (leaveId == null || leaveId <= 0) {

            throw new BadRequestException(
                    "INVALID_LEAVE_ID",
                    "Izin ID bilgisi gecersiz");
        }
    }

    // ==========================================
    // TIME HELPERS
    // ==========================================

    private LocalDateTime getCurrentDateTime() {

        return LocalDateTime.now(ZONE_ID);
    }

    private DayOfWeek getCurrentDay() {

        return LocalDate.now(ZONE_ID)
                .getDayOfWeek();
    }

    // ==========================================
    // GET ALL OWN WORKING HOURS
    // ==========================================

    public List<EmployeeOwnWorkingHoursResponse>
            getMyWorkingHours(
                    AuthenticatedUserPrincipal principal) {

        Employee employee =
                getCurrentEmployee(principal);

        return workingHoursRepository
                .findByEmployeeId(employee.getId())
                .stream()
                .sorted(Comparator.comparingInt(
                        hours -> hours.getDayOfWeek().getValue()))
                .map(EmployeeOwnWorkingHoursResponse::new)
                .toList();
    }

    // ==========================================
    // WORKING HOURS BY DAY HELPER
    // ==========================================

    private EmployeeOwnWorkingHoursResponse
            getWorkingHoursByDay(
                    Long employeeId,
                    DayOfWeek day) {

        EmployeeWorkingHours workingHours =
                workingHoursRepository
                        .findByEmployeeIdAndDayOfWeek(
                                employeeId,
                                day)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "WORKING_HOURS_NOT_FOUND",
                                        "Bu gun icin calisma saatleri bulunamadi"));

        return new EmployeeOwnWorkingHoursResponse(
                workingHours);
    }

    // ==========================================
    // GET TODAY WORKING HOURS
    // ==========================================

    public EmployeeOwnWorkingHoursResponse
            getTodayWorkingHours(
                    AuthenticatedUserPrincipal principal) {

        Employee employee =
                getCurrentEmployee(principal);

        DayOfWeek today = getCurrentDay();

        return getWorkingHoursByDay(
                employee.getId(),
                today);
    }

    // ==========================================
    // GET OWN WORKING HOURS BY DAY
    // ==========================================

    public EmployeeOwnWorkingHoursResponse
            getMyWorkingHoursByDay(
                    DayOfWeek day,
                    AuthenticatedUserPrincipal principal) {

        Employee employee =
                getCurrentEmployee(principal);

        if (day == null) {

            throw new BadRequestException(
                    "DAY_REQUIRED",
                    "Gun bilgisi zorunludur");
        }

        return getWorkingHoursByDay(
                employee.getId(),
                day);
    }

    // ==========================================
    // GET ALL OWN SERVICES
    // ==========================================

    public List<EmployeeOwnServiceResponse>
            getMyServices(
                    AuthenticatedUserPrincipal principal) {

        Employee employee =
                getCurrentEmployee(principal);

        return assignmentRepository
                .findOwnServices(employee.getId())
                .stream()
                .map(EmployeeOwnServiceResponse::new)
                .toList();
    }

    // ==========================================
    // GET OWN SERVICE DETAIL
    // ==========================================

    public EmployeeOwnServiceResponse
            getMyServiceById(
                    Long serviceId,
                    AuthenticatedUserPrincipal principal) {

        Employee employee =
                getCurrentEmployee(principal);

        validateServiceId(serviceId);

        EmployeeServiceAssignment assignment =
                assignmentRepository
                        .findOwnServiceById(
                                employee.getId(),
                                serviceId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "SERVICE_NOT_FOUND",
                                        "Hizmet bulunamadi"));

        return new EmployeeOwnServiceResponse(
                assignment);
    }

    // ==========================================
    // GET ALL OWN LEAVES
    // ==========================================

    public List<EmployeeOwnLeaveResponse>
            getMyLeaves(
                    AuthenticatedUserPrincipal principal) {

        Employee employee =
                getCurrentEmployee(principal);

        LocalDateTime now = getCurrentDateTime();

        return leaveRepository
                .findByEmployeeIdOrderByStartDateTimeAsc(
                        employee.getId())
                .stream()
                .map(leave ->
                        new EmployeeOwnLeaveResponse(
                                leave,
                                now))
                .toList();
    }

    // ==========================================
    // GET UPCOMING LEAVES
    // ==========================================

    public List<EmployeeOwnLeaveResponse>
            getUpcomingLeaves(
                    AuthenticatedUserPrincipal principal) {

        Employee employee =
                getCurrentEmployee(principal);

        LocalDateTime now = getCurrentDateTime();

        return leaveRepository
                .findUpcomingLeaves(
                        employee.getId(),
                        now)
                .stream()
                .map(leave ->
                        new EmployeeOwnLeaveResponse(
                                leave,
                                now))
                .toList();
    }

    // ==========================================
    // GET CURRENT LEAVES
    // ==========================================

    public List<EmployeeOwnLeaveResponse>
            getCurrentLeaves(
                    AuthenticatedUserPrincipal principal) {

        Employee employee =
                getCurrentEmployee(principal);

        LocalDateTime now = getCurrentDateTime();

        return leaveRepository
                .findCurrentLeaves(
                        employee.getId(),
                        now)
                .stream()
                .map(leave ->
                        new EmployeeOwnLeaveResponse(
                                leave,
                                now))
                .toList();
    }

    // ==========================================
    // GET OWN LEAVE DETAIL
    // ==========================================

    public EmployeeOwnLeaveResponse
            getMyLeaveById(
                    Long leaveId,
                    AuthenticatedUserPrincipal principal) {

        Employee employee =
                getCurrentEmployee(principal);

        validateLeaveId(leaveId);

        EmployeeLeave leave =
                leaveRepository
                        .findByIdAndEmployeeId(
                                leaveId,
                                employee.getId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "LEAVE_NOT_FOUND",
                                        "Izin bulunamadi"));

        LocalDateTime now = getCurrentDateTime();

        return new EmployeeOwnLeaveResponse(
                leave,
                now);
    }
}