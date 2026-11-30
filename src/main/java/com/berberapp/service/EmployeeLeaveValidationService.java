package com.berberapp.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;

import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeLeave;

import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.LeaveType;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ConflictException;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.EmployeeLeaveRepository;

@Service
public class EmployeeLeaveValidationService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final EmployeeLeaveRepository leaveRepository;

    private final AppointmentRepository appointmentRepository;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private static final int MAX_REASON_LENGTH = 1000;

    private static final List<AppointmentStatus>
            BLOCKING_STATUSES =
                List.copyOf(
                    AppointmentStatus.blockingStatuses());

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeLeaveValidationService(

            EmployeeLeaveRepository leaveRepository,

            AppointmentRepository appointmentRepository) {

        this.leaveRepository = leaveRepository;

        this.appointmentRepository = appointmentRepository;
    }

    // ==========================================
    // CHECK EMPLOYEE ACTIVE
    // ==========================================

    public void validateActiveEmployee(Employee employee) {

        if (!employee.isActive()) {

            throw new BadRequestException(
                    "EMPLOYEE_INACTIVE",
                    "Pasif calisan icin izin tanimlanamaz");
        }
    }

    // ==========================================
    // VALIDATE LEAVE TYPE
    // ==========================================

    public void validateLeaveType(LeaveType leaveType) {

        if (leaveType == null) {

            throw new BadRequestException(
                    "INVALID_LEAVE_TYPE",
                    "Izin turu zorunludur");
        }
    }

    // ==========================================
    // VALIDATE DATE RANGE
    // ==========================================

    public void validateDateRange(

            LocalDateTime startDateTime,

            LocalDateTime endDateTime) {

        if (startDateTime == null
                || endDateTime == null) {

            throw new BadRequestException(
                    "INVALID_LEAVE_DATE",
                    "Baslangic ve bitis tarihleri zorunludur");
        }

        if (!startDateTime.isBefore(endDateTime)) {

            throw new BadRequestException(
                    "INVALID_LEAVE_DATE",
                    "Baslangic tarihi bitis tarihinden "
                    + "once olmalidir");
        }
    }

    // ==========================================
    // VALIDATE FUTURE START DATE
    // ==========================================

    public void validateFutureStartDate(
            LocalDateTime startDateTime) {

        if (startDateTime == null) {

            throw new BadRequestException(
                    "INVALID_LEAVE_DATE",
                    "Baslangic tarihi zorunludur");
        }

        LocalDateTime now =
                LocalDateTime.now(ZONE_ID);

        if (!startDateTime.isAfter(now)) {

            throw new BadRequestException(
                    "LEAVE_IN_PAST",
                    "Izin baslangici gelecekte olmalidir");
        }
    }

    // ==========================================
    // VALIDATE REASON
    // ==========================================

    public void validateReason(String reason) {

        if (reason != null
                && reason.length() > MAX_REASON_LENGTH) {

            throw new BadRequestException(
                    "INVALID_LEAVE_REASON",
                    "Izin aciklamasi en fazla "
                    + "1000 karakter olabilir");
        }
    }

    // ==========================================
    // NORMALIZE REASON
    // ==========================================

    public String normalizeReason(String reason) {

        if (reason == null || reason.isBlank()) {

            return null;
        }

        return reason.trim();
    }

    // ==========================================
    // VALIDATE LEAVE DETAILS
    // ==========================================

    public void validateLeaveDetails(

            LeaveType leaveType,

            LocalDateTime startDateTime,

            LocalDateTime endDateTime,

            String reason) {

        validateLeaveType(leaveType);

        validateDateRange(
                startDateTime,
                endDateTime);

        validateFutureStartDate(startDateTime);

        validateReason(reason);
    }

    // ==========================================
    // VALIDATE LEAVE NOT STARTED
    // ==========================================

    public void validateLeaveNotStarted(
            EmployeeLeave leave) {

        LocalDateTime now =
                LocalDateTime.now(ZONE_ID);

        if (!leave.getStartDateTime().isAfter(now)) {

            throw new ConflictException(
                    "LEAVE_ALREADY_STARTED",
                    "Baslamis veya tamamlanmis izin "
                    + "degistirilemez");
        }
    }

    // ==========================================
    // CHECK OVERLAPPING LEAVES
    // ==========================================

    public boolean hasOverlappingLeaves(

            Long employeeId,

            LocalDateTime startDateTime,

            LocalDateTime endDateTime,

            Long excludedLeaveId) {

        return leaveRepository
                .findOverlappingLeaves(
                        employeeId,
                        startDateTime,
                        endDateTime)
                .stream()
                .anyMatch(leave ->

                    excludedLeaveId == null

                    || !excludedLeaveId.equals(
                            leave.getId()));
    }

    // ==========================================
    // VALIDATE OVERLAPPING LEAVES
    // ==========================================

    public void checkOverlappingLeaves(

            Long employeeId,

            LocalDateTime startDateTime,

            LocalDateTime endDateTime,

            Long excludedLeaveId) {

        if (hasOverlappingLeaves(
                employeeId,
                startDateTime,
                endDateTime,
                excludedLeaveId)) {

            throw new ConflictException(
                    "OVERLAPPING_LEAVE",
                    "Belirtilen tarihlerde baska "
                    + "bir izin bulunuyor");
        }
    }

    // ==========================================
    // COUNT CONFLICTING APPOINTMENTS
    // ==========================================

    public int countConflictingAppointments(

            Long employeeId,

            LocalDateTime startDateTime,

            LocalDateTime endDateTime) {

        return appointmentRepository
                .findOverlappingAppointments(
                        employeeId,
                        startDateTime,
                        endDateTime,
                        BLOCKING_STATUSES)
                .size();
    }

    // ==========================================
    // CHECK APPOINTMENT CONFLICT
    // ==========================================

    public void checkAppointmentConflict(

            Long employeeId,

            LocalDateTime startDateTime,

            LocalDateTime endDateTime) {

        int conflictCount =
                countConflictingAppointments(
                        employeeId,
                        startDateTime,
                        endDateTime);

        if (conflictCount > 0) {

            throw new ConflictException(
                    "LEAVE_APPOINTMENT_CONFLICT",
                    "Belirtilen izin araliginda "
                    + conflictCount
                    + " aktif randevu bulunuyor");
        }
    }

    // ==========================================
    // VALIDATE LEAVE AVAILABILITY
    // ==========================================

    public void validateLeaveAvailability(

            Long employeeId,

            LocalDateTime startDateTime,

            LocalDateTime endDateTime,

            Long excludedLeaveId) {

        checkOverlappingLeaves(
                employeeId,
                startDateTime,
                endDateTime,
                excludedLeaveId);

        checkAppointmentConflict(
                employeeId,
                startDateTime,
                endDateTime);
    }
}