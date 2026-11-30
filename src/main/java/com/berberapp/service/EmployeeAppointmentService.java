package com.berberapp.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.EmployeeAppointmentResponse;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

@Service
@Transactional(readOnly = true)
public class EmployeeAppointmentService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
        ZoneId.of("Europe/Istanbul");

    private static final int MAX_DATE_RANGE_DAYS = 31;

    private static final int DEFAULT_UPCOMING_LIMIT = 20;

    private static final int MAX_UPCOMING_LIMIT = 100;

    private static final List<AppointmentStatus>
        UPCOMING_STATUSES = List.of(
            AppointmentStatus.PENDING,
            AppointmentStatus.CONFIRMED
        );

    // ==========================================
    // REPOSITORIES
    // ==========================================

    private final AppointmentRepository
        appointmentRepository;

    private final EmployeeRepository
        employeeRepository;

    private final UserRepository
        userRepository;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeAppointmentService(

            AppointmentRepository appointmentRepository,

            EmployeeRepository employeeRepository,

            UserRepository userRepository) {

        this.appointmentRepository =
            appointmentRepository;

        this.employeeRepository =
            employeeRepository;

        this.userRepository =
            userRepository;
    }

    // ==========================================
    // GET MY APPOINTMENTS
    // ==========================================

    public List<EmployeeAppointmentResponse>
            getMyAppointments(

                LocalDate startDate,

                LocalDate endDate,

                AppointmentStatus status,

                String email) {

        Employee employee =
            getCurrentEmployee(email);

        validateDateRange(startDate, endDate);

        LocalDateTime startDateTime =
            startDate.atStartOfDay();

        LocalDateTime endDateTime =
            endDate.plusDays(1).atStartOfDay();

        List<Appointment> appointments =
            appointmentRepository
                .findFilteredEmployeeAppointments(
                    employee.getId(),
                    startDateTime,
                    endDateTime,
                    status
                );

        return toResponseList(appointments);
    }

    // ==========================================
    // GET MY APPOINTMENT BY ID
    // ==========================================

    public EmployeeAppointmentResponse
            getMyAppointmentById(

                Long appointmentId,

                String email) {

        Employee employee =
            getCurrentEmployee(email);

        validateAppointmentId(appointmentId);

        Appointment appointment =
            appointmentRepository
                .findByIdAndEmployeeId(
                    appointmentId,
                    employee.getId()
                )
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "APPOINTMENT_NOT_FOUND",
                        "Randevu bulunamadi"
                    )
                );

        return new EmployeeAppointmentResponse(
            appointment
        );
    }

    // ==========================================
    // GET TODAY APPOINTMENTS
    // ==========================================

    public List<EmployeeAppointmentResponse>
            getTodayAppointments(String email) {

        Employee employee =
            getCurrentEmployee(email);

        LocalDate today =
            LocalDate.now(ZONE_ID);

        LocalDateTime startDateTime =
            today.atStartOfDay();

        LocalDateTime endDateTime =
            today.plusDays(1).atStartOfDay();

        List<Appointment> appointments =
            appointmentRepository
                .findFilteredEmployeeAppointments(
                    employee.getId(),
                    startDateTime,
                    endDateTime,
                    null
                );

        return toResponseList(appointments);
    }

    // ==========================================
    // GET UPCOMING APPOINTMENTS
    // ==========================================

    public List<EmployeeAppointmentResponse>
            getUpcomingAppointments(

                Integer limit,

                String email) {

        Employee employee =
            getCurrentEmployee(email);

        int validatedLimit =
            validateLimit(limit);

        LocalDateTime now =
            LocalDateTime.now(ZONE_ID);

        List<Appointment> appointments =
            appointmentRepository
                .findUpcomingEmployeeAppointments(
                    employee.getId(),
                    now,
                    UPCOMING_STATUSES,
                    PageRequest.of(
                        0,
                        validatedLimit
                    )
                );

        return toResponseList(appointments);
    }

    // ==========================================
    // GET CURRENT EMPLOYEE
    // ==========================================

    private Employee getCurrentEmployee(
            String email) {

        if (email == null || email.isBlank()) {

            throw new UnauthorizedException(
                "USER_NOT_FOUND",
                "Kullanici bulunamadi"
            );
        }

        User user =
            userRepository.findByEmail(email)

                .orElseThrow(() ->
                    new UnauthorizedException(
                        "USER_NOT_FOUND",
                        "Kullanici bulunamadi"
                    )
                );

        // Hesap aktif mi?

        if (!user.isActive()) {

            throw new ForbiddenException(
                "ACCOUNT_INACTIVE",
                "Kullanici hesabi aktif degil"
            );
        }

        // Kullanici EMPLOYEE rolunde mi?

        if (!"EMPLOYEE".equals(user.getRole())) {

            throw new ForbiddenException(
                "EMPLOYEE_ROLE_REQUIRED",
                "Bu islem icin calisan yetkisi gerekli"
            );
        }

        // Zorunlu sifre degisikligi tamamlandi mi?

        if (user.isPasswordChangeRequired()) {

            throw new ForbiddenException(
                "PASSWORD_CHANGE_REQUIRED",
                "Devam etmeden once sifrenizi degistirmelisiniz"
            );
        }

        // Kullaniciya bagli calisan kaydini bul

        Employee employee =
            employeeRepository
                .findByUserId(user.getId())

                .orElseThrow(() ->
                    new ForbiddenException(
                        "EMPLOYEE_ACCOUNT_NOT_LINKED",
                        "Kullaniciya bagli calisan kaydi bulunamadi"
                    )
                );

        // Calisan kaydi aktif mi?

        if (!employee.isActive()) {

            throw new ForbiddenException(
                "EMPLOYEE_INACTIVE",
                "Calisan kaydi aktif degil"
            );
        }

        return employee;
    }

    // ==========================================
    // VALIDATE DATE RANGE
    // ==========================================

    private void validateDateRange(

            LocalDate startDate,

            LocalDate endDate) {

        if (startDate == null || endDate == null) {

            throw new BadRequestException(
                "DATE_RANGE_REQUIRED",
                "Baslangic ve bitis tarihi zorunludur"
            );
        }

        if (endDate.isBefore(startDate)) {

            throw new BadRequestException(
                "INVALID_DATE_RANGE",
                "Bitis tarihi baslangic tarihinden once olamaz"
            );
        }

        long totalDays =
            ChronoUnit.DAYS.between(
                startDate,
                endDate
            ) + 1;

        if (totalDays > MAX_DATE_RANGE_DAYS) {

            throw new BadRequestException(
                "DATE_RANGE_TOO_LARGE",
                "Tarih araligi en fazla 31 gun olabilir"
            );
        }

        // endDate.plusDays(1) tasmasini engelle

        if (LocalDate.MAX.equals(endDate)) {

            throw new BadRequestException(
                "INVALID_DATE_RANGE",
                "Gecersiz bitis tarihi"
            );
        }
    }

    // ==========================================
    // VALIDATE APPOINTMENT ID
    // ==========================================

    private void validateAppointmentId(
            Long appointmentId) {

        if (appointmentId == null
                || appointmentId <= 0) {

            throw new BadRequestException(
                "INVALID_APPOINTMENT_ID",
                "Randevu ID pozitif olmalidir"
            );
        }
    }

    // ==========================================
    // VALIDATE UPCOMING LIMIT
    // ==========================================

    private int validateLimit(Integer limit) {

        if (limit == null) {

            return DEFAULT_UPCOMING_LIMIT;
        }

        if (limit < 1
                || limit > MAX_UPCOMING_LIMIT) {

            throw new BadRequestException(
                "INVALID_LIMIT",
                "Kayit limiti 1 ile 100 arasinda olmalidir"
            );
        }

        return limit;
    }

    // ==========================================
    // CONVERT APPOINTMENTS TO DTO
    // ==========================================

    private List<EmployeeAppointmentResponse>
            toResponseList(
                List<Appointment> appointments) {

        return appointments.stream()

            .map(EmployeeAppointmentResponse::new)

            .toList();
    }
}