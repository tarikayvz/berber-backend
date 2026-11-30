package com.berberapp.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import com.berberapp.enums.AuditAction;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.AppointmentRequest;
import com.berberapp.dto.AppointmentResponse;
import com.berberapp.dto.AvailabilityResponse;
import com.berberapp.dto.AvailableSlotResponse;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;

@Service
public class AppointmentService {

    private AuditLogService auditLogService;

    @Autowired
    public void setAuditLogService(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    private void audit(Long actorId, String role, AuditAction action, String target, Long id, String reason) {
        if (auditLogService != null) {
            auditLogService.recordSuccess(actorId, role, action, target, id, reason);
        }
    }


    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final AppointmentRepository appointmentRepository;

    private final UserRepository userRepository;

    private final EmployeeRepository employeeRepository;

    private final BarberServiceRepository barberServiceRepository;

    private final AvailabilityService availabilityService;

    private final AppointmentNotificationService
            appointmentNotificationService;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private static final List<AppointmentStatus>
            BLOCKING_STATUSES =
                List.copyOf(
                    AppointmentStatus.blockingStatuses());

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AppointmentService(

            AppointmentRepository appointmentRepository,

            UserRepository userRepository,

            EmployeeRepository employeeRepository,

            BarberServiceRepository barberServiceRepository,

            AvailabilityService availabilityService,

            AppointmentNotificationService
                    appointmentNotificationService) {

        this.appointmentRepository =
                appointmentRepository;

        this.userRepository =
                userRepository;

        this.employeeRepository =
                employeeRepository;

        this.barberServiceRepository =
                barberServiceRepository;

        this.availabilityService =
                availabilityService;

        this.appointmentNotificationService =
                appointmentNotificationService;
    }

    // ==========================================
    // MUSTERI ROLUNU KONTROL ET
    // ==========================================

    private void validateCustomerRole(User user) {

        if (!"CUSTOMER".equals(user.getRole())) {

            throw new ForbiddenException(
                "CUSTOMER_ROLE_REQUIRED",
                "Bu islem icin musteri olmalisiniz");
        }
    }

    // ==========================================
    // MEVCUT MUSTERIYI GETIR
    // ==========================================

    private User getCurrentCustomer(String email) {

        User user = userRepository.findByEmail(email)
            .orElseThrow(() ->
                new UnauthorizedException(
                    "USER_NOT_FOUND",
                    "Kullanici bulunamadi"));

        validateCustomerRole(user);

        return user;
    }

    // ==========================================
    // MUSTERIYI KILITLE
    // ==========================================

    private User lockCustomer(String email) {

        User user = userRepository
            .findByEmailForUpdate(email)
            .orElseThrow(() ->
                new UnauthorizedException(
                    "USER_NOT_FOUND",
                    "Kullanici bulunamadi"));

        validateCustomerRole(user);

        return user;
    }

    // ==========================================
    // CALISANI KILITLE
    // ==========================================

    private Employee lockEmployee(Long employeeId) {

        return employeeRepository
            .findByIdForUpdate(employeeId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "EMPLOYEE_NOT_FOUND",
                    "Calisan bulunamadi"));
    }

    // ==========================================
    // HIZMETI KILITLE
    // ==========================================

    private BarberService lockService(Long serviceId) {

        return barberServiceRepository
            .findByIdForUpdate(serviceId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "SERVICE_NOT_FOUND",
                    "Hizmet bulunamadi"));
    }

    // ==========================================
    // RANDEVU ISTEGINI DOGRULA
    // ==========================================

    private void validateRequest(
            AppointmentRequest request) {

        if (request == null) {

            throw new BadRequestException(
                "INVALID_REQUEST",
                "Randevu bilgileri zorunludur");
        }

        if (request.getEmployeeId() == null
                || request.getEmployeeId() <= 0) {

            throw new BadRequestException(
                "INVALID_EMPLOYEE_ID",
                "Gecersiz calisan ID");
        }

        if (request.getServiceId() == null
                || request.getServiceId() <= 0) {

            throw new BadRequestException(
                "INVALID_SERVICE_ID",
                "Gecersiz hizmet ID");
        }

        if (request.getStartDateTime() == null) {

            throw new BadRequestException(
                "INVALID_START_DATE",
                "Randevu baslangic tarihi zorunludur");
        }

        LocalDateTime now =
            LocalDateTime.now(ZONE_ID);

        if (!request.getStartDateTime().isAfter(now)) {

            throw new BadRequestException(
                "APPOINTMENT_IN_PAST",
                "Gecmis zamana randevu alinamaz");
        }

        if (request.getCustomerNote() != null
                && request.getCustomerNote().length() > 1000) {

            throw new BadRequestException(
                "INVALID_CUSTOMER_NOTE",
                "Musteri notu en fazla 1000 karakter olabilir");
        }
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
    }

    // ==========================================
    // MUSAIT RANDEVU SAATINI BUL
    // ==========================================

    private AvailableSlotResponse findAvailableSlot(
            Employee employee,
            BarberService service,
            LocalDateTime requestedStart) {

        AvailabilityResponse availability =
            availabilityService.getAvailableSlots(
                employee.getId(),
                service.getId(),
                requestedStart.toLocalDate());

        return availability.getAvailableSlots()
            .stream()
            .filter(slot ->
                slot.getStartDateTime()
                    .equals(requestedStart))
            .findFirst()
            .orElseThrow(() ->
                new ConflictException(
                    "SLOT_NOT_AVAILABLE",
                    "Secilen randevu saati artik musait degil"));
    }

    // ==========================================
    // MUSTERININ RANDEVULARINI KONTROL ET
    // ==========================================

    private void checkCustomerConflict(
            Long customerId,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime) {

        List<Appointment> appointments =
            appointmentRepository
                .findOverlappingCustomerAppointments(
                    customerId,
                    startDateTime,
                    endDateTime,
                    BLOCKING_STATUSES);

        if (!appointments.isEmpty()) {

            throw new ConflictException(
                "CUSTOMER_APPOINTMENT_CONFLICT",
                "Bu saat araliginda baska bir randevunuz bulunuyor");
        }
    }

    // ==========================================
    // RANDEVU OLUSTUR
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AppointmentResponse createAppointment(
            AppointmentRequest request,
            String email) {

        validateRequest(request);

        // Kilit sirasi:
        // Customer -> Employee -> Service

        User customer = lockCustomer(email);

        Employee employee =
            lockEmployee(request.getEmployeeId());

        BarberService service =
            lockService(request.getServiceId());

        validateEmployeeAndService(
            employee,
            service);

        AvailableSlotResponse selectedSlot =
            findAvailableSlot(
                employee,
                service,
                request.getStartDateTime());

        LocalDateTime startDateTime =
            selectedSlot.getStartDateTime();

        LocalDateTime endDateTime =
            selectedSlot.getEndDateTime();

        checkCustomerConflict(
            customer.getId(),
            startDateTime,
            endDateTime);

        // Kilit beklerken randevu saati gecmis olabilir.

        if (!startDateTime.isAfter(
                LocalDateTime.now(ZONE_ID))) {

            throw new ConflictException(
                "SLOT_NOT_AVAILABLE",
                "Secilen randevu saati artik musait degil");
        }

        Appointment appointment =
            new Appointment();

        appointment.setCustomer(customer);

        appointment.setEmployee(employee);

        appointment.setBarberShop(
            employee.getBarberShop());

        appointment.setService(service);

        // Hizmet bilgilerinin anlik kopyasi.

        appointment.setServiceName(
            service.getName());

        appointment.setTotalPrice(
            service.getPrice());

        appointment.setDurationMinutes(
            service.getDurationMinutes());

        appointment.setStartDateTime(
            startDateTime);

        appointment.setEndDateTime(
            endDateTime);

        appointment.setStatus(
            AppointmentStatus.PENDING);

        appointment.setCustomerNote(
            request.getCustomerNote() == null
                ? null
                : request.getCustomerNote().trim());

        // ==========================================
        // RANDEVUYU VERITABANINA KAYDET
        // ==========================================

        Appointment savedAppointment =
            appointmentRepository.saveAndFlush(
                appointment);

        // ==========================================
        // ISLETME SAHIBINE BILDIRIM OLUSTUR
        // ==========================================

        appointmentNotificationService
            .notifyAppointmentCreated(savedAppointment);

        // ==========================================
        // RESPONSE DON
        // ==========================================

        audit(customer.getId(), customer.getRole(), AuditAction.APPOINTMENT_CREATED, "APPOINTMENT", savedAppointment.getId(), null);
        return new AppointmentResponse(
            savedAppointment);
    }

    // ==========================================
    // MUSTERININ RANDEVULARINI LISTELE
    // ==========================================

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getMyAppointments(
            String email) {

        User customer =
            getCurrentCustomer(email);

        return appointmentRepository
            .findByCustomerIdOrderByStartDateTimeDesc(
                customer.getId())
            .stream()
            .map(AppointmentResponse::new)
            .toList();
    }

    // ==========================================
    // MUSTERININ RANDEVU DETAYINI GETIR
    // ==========================================

    @Transactional(readOnly = true)
    public AppointmentResponse getMyAppointmentById(
            Long appointmentId,
            String email) {

        User customer =
            getCurrentCustomer(email);

        Appointment appointment =
            appointmentRepository
                .findByIdAndCustomerId(
                    appointmentId,
                    customer.getId())
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "APPOINTMENT_NOT_FOUND",
                        "Randevu bulunamadi"));

        return new AppointmentResponse(
            appointment);
    }
}