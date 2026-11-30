
package com.berberapp.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.AvailabilityResponse;
import com.berberapp.dto.AvailableSlotResponse;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeLeave;
import com.berberapp.entity.EmployeeWorkingHours;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ResourceNotFoundException;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.EmployeeLeaveRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
import com.berberapp.repository.EmployeeWorkingHoursRepository;

@Service
public class AvailabilityService {

    private final EmployeeRepository employeeRepository;

    private final BarberServiceRepository
        barberServiceRepository;

    private final EmployeeServiceAssignmentRepository
        assignmentRepository;

    private final EmployeeWorkingHoursRepository
        workingHoursRepository;

    private final EmployeeLeaveRepository leaveRepository;

    private final AppointmentRepository appointmentRepository;

    private static final ZoneId ZONE_ID =
        ZoneId.of("Europe/Istanbul");

    private static final int SLOT_INTERVAL_MINUTES = 15;

    private static final List<AppointmentStatus>
        BLOCKING_STATUSES =
            List.copyOf(
                AppointmentStatus.blockingStatuses());

    public AvailabilityService(
            EmployeeRepository employeeRepository,
            BarberServiceRepository barberServiceRepository,
            EmployeeServiceAssignmentRepository assignmentRepository,
            EmployeeWorkingHoursRepository workingHoursRepository,
            EmployeeLeaveRepository leaveRepository,
            AppointmentRepository appointmentRepository) {

        this.employeeRepository = employeeRepository;

        this.barberServiceRepository =
            barberServiceRepository;

        this.assignmentRepository =
            assignmentRepository;

        this.workingHoursRepository =
            workingHoursRepository;

        this.leaveRepository = leaveRepository;

        this.appointmentRepository =
            appointmentRepository;
    }

    // ==========================================
    // ISTEK BILGILERINI DOGRULA
    // ==========================================

    private void validateRequest(
            Long employeeId,
            Long serviceId,
            LocalDate date) {

        if (employeeId == null || employeeId <= 0) {

            throw new BadRequestException(
                "INVALID_EMPLOYEE_ID",
                "Gecersiz calisan ID");
        }

        if (serviceId == null || serviceId <= 0) {

            throw new BadRequestException(
                "INVALID_SERVICE_ID",
                "Gecersiz hizmet ID");
        }

        if (date == null) {

            throw new BadRequestException(
                "INVALID_DATE",
                "Randevu tarihi zorunludur");
        }

        if (date.isBefore(LocalDate.now(ZONE_ID))) {

            throw new BadRequestException(
                "DATE_IN_PAST",
                "Gecmis tarih icin randevu alinamaz");
        }
    }

    // ==========================================
    // CALISANI GETIR
    // ==========================================

    private Employee getEmployee(Long employeeId) {

        return employeeRepository.findById(employeeId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "EMPLOYEE_NOT_FOUND",
                    "Calisan bulunamadi"));
    }

    // ==========================================
    // HIZMETI GETIR
    // ==========================================

    private BarberService getService(Long serviceId) {

        return barberServiceRepository.findById(serviceId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "SERVICE_NOT_FOUND",
                    "Hizmet bulunamadi"));
    }

    // ==========================================
    // CALISAN VE HIZMETI DOGRULA
    // ==========================================

    private void validateEmployeeAndService(
            Employee employee,
            BarberService service) {

        if (!employee.isActive()) {

            throw new BadRequestException(
                "EMPLOYEE_INACTIVE",
                "Calisan aktif degil");
        }

        if (!service.isActive()) {

            throw new BadRequestException(
                "SERVICE_INACTIVE",
                "Hizmet aktif degil");
        }

        if (!employee.getBarberShop().getId()
                .equals(service.getBarberShop().getId())) {

            throw new BadRequestException(
                "DIFFERENT_BARBER_SHOPS",
                "Calisan ve hizmet ayni isletmeye ait olmalidir");
        }

        boolean assigned =
            assignmentRepository
                .existsByEmployeeIdAndServiceId(
                    employee.getId(),
                    service.getId());

        if (!assigned) {

            throw new BadRequestException(
                "SERVICE_NOT_ASSIGNED",
                "Calisan bu hizmeti veremiyor");
        }
    }

    // ==========================================
    // HIZMET SURESINI DOGRULA
    // ==========================================

    private int getServiceDuration(
            BarberService service) {

        Integer duration =
            service.getDurationMinutes();

        if (duration == null
                || duration < 5
                || duration > 480) {

            throw new IllegalStateException(
                "Gecersiz hizmet suresi. Hizmet ID: "
                    + service.getId());
        }

        return duration;
    }

    // ==========================================
    // CALISMA SAATLERINI DOGRULA
    // ==========================================

    private void validateWorkingHours(
            EmployeeWorkingHours hours) {

        if (hours.getStartTime() == null
                || hours.getEndTime() == null
                || !hours.getStartTime()
                    .isBefore(hours.getEndTime())) {

            throw new IllegalStateException(
                "Gecersiz calisma saati kaydi. ID: "
                    + hours.getId());
        }
    }

    // ==========================================
    // IKI ZAMAN ARALIGI CAKISIYOR MU?
    // ==========================================

    private boolean overlaps(
            LocalDateTime firstStart,
            LocalDateTime firstEnd,
            LocalDateTime secondStart,
            LocalDateTime secondEnd) {

        return firstStart.isBefore(secondEnd)
            && firstEnd.isAfter(secondStart);
    }

    // ==========================================
    // IZIN CAKISMASI KONTROLU
    // ==========================================

    private boolean hasLeaveConflict(
            LocalDateTime slotStart,
            LocalDateTime slotEnd,
            List<EmployeeLeave> leaves) {

        return leaves.stream()
            .anyMatch(leave ->
                overlaps(
                    slotStart,
                    slotEnd,
                    leave.getStartDateTime(),
                    leave.getEndDateTime()));
    }

    // ==========================================
    // RANDEVU CAKISMASI KONTROLU
    // ==========================================

    private boolean hasAppointmentConflict(
            LocalDateTime slotStart,
            LocalDateTime slotEnd,
            List<Appointment> appointments) {

        return appointments.stream()
            .anyMatch(appointment ->
                overlaps(
                    slotStart,
                    slotEnd,
                    appointment.getStartDateTime(),
                    appointment.getEndDateTime()));
    }

    // ==========================================
    // RESPONSE OLUSTUR
    // ==========================================

    private AvailabilityResponse buildResponse(
            Employee employee,
            BarberService service,
            LocalDate date,
            int duration,
            List<AvailableSlotResponse> slots) {

        return new AvailabilityResponse(

            employee.getBarberShop().getId(),

            employee.getId(),

            employee.getName(),

            service.getId(),

            service.getName(),

            service.getPrice(),

            duration,

            date,

            slots
        );
    }

    // ==========================================
    // MUSSAIT RANDEVU SAATLERINI GETIR
    // ==========================================

    @Transactional(readOnly = true)
    public AvailabilityResponse getAvailableSlots(
            Long employeeId,
            Long serviceId,
            LocalDate date) {

        validateRequest(
            employeeId,
            serviceId,
            date);

        Employee employee =
            getEmployee(employeeId);

        BarberService service =
            getService(serviceId);

        validateEmployeeAndService(
            employee,
            service);

        int duration =
            getServiceDuration(service);

        EmployeeWorkingHours workingHours =
            workingHoursRepository
                .findByEmployeeIdAndDayOfWeek(
                    employeeId,
                    date.getDayOfWeek())
                .orElse(null);

        // Calisan bu gunde calismiyorsa
        // bos liste dondur.

        if (workingHours == null
                || !workingHours.isWorkingDay()) {

            return buildResponse(
                employee,
                service,
                date,
                duration,
                List.of());
        }

        validateWorkingHours(workingHours);

        LocalDateTime workStart =
            date.atTime(
                workingHours.getStartTime());

        LocalDateTime workEnd =
            date.atTime(
                workingHours.getEndTime());

        // Calisma saatleriyle cakisan izinleri getir.

        List<EmployeeLeave> leaves =
            leaveRepository.findOverlappingLeaves(
                employeeId,
                workStart,
                workEnd);

        // Calisma saatleriyle cakisan
        // aktif randevulari getir.

        List<Appointment> appointments =
            appointmentRepository
                .findOverlappingAppointments(
                    employeeId,
                    workStart,
                    workEnd,
                    BLOCKING_STATUSES);

        List<AvailableSlotResponse> availableSlots =
            new ArrayList<>();

        LocalDateTime now =
            LocalDateTime.now(ZONE_ID);

        LocalDateTime slotStart = workStart;

        // 15 dakikalik baslangic araliklari olustur.

        while (!slotStart.plusMinutes(duration)
                .isAfter(workEnd)) {

            LocalDateTime slotEnd =
                slotStart.plusMinutes(duration);

            boolean futureSlot =
                slotStart.isAfter(now);

            boolean leaveConflict =
                hasLeaveConflict(
                    slotStart,
                    slotEnd,
                    leaves);

            boolean appointmentConflict =
                hasAppointmentConflict(
                    slotStart,
                    slotEnd,
                    appointments);

            if (futureSlot
                    && !leaveConflict
                    && !appointmentConflict) {

                availableSlots.add(
                    new AvailableSlotResponse(
                        slotStart,
                        slotEnd));
            }

            slotStart = slotStart.plusMinutes(
                SLOT_INTERVAL_MINUTES);
        }

        return buildResponse(
            employee,
            service,
            date,
            duration,
            availableSlots);
    }
}
