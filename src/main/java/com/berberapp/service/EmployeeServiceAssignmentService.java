package com.berberapp.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.EmployeeServiceAssignmentResponse;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeServiceAssignment;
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
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
import com.berberapp.repository.UserRepository;

@Service
public class EmployeeServiceAssignmentService {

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
    // DEPENDENCIES
    // ==========================================

    private final EmployeeServiceAssignmentRepository
        assignmentRepository;

    private final EmployeeRepository
        employeeRepository;

    private final BarberServiceRepository
        barberServiceRepository;

    private final UserRepository
        userRepository;

    private final AppointmentRepository
        appointmentRepository;

    private final EmployeeNotificationService
        employeeNotificationService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeServiceAssignmentService(

            EmployeeServiceAssignmentRepository
                assignmentRepository,

            EmployeeRepository employeeRepository,

            BarberServiceRepository barberServiceRepository,

            UserRepository userRepository,

            AppointmentRepository appointmentRepository,

            EmployeeNotificationService
                employeeNotificationService) {

        this.assignmentRepository =
            assignmentRepository;

        this.employeeRepository =
            employeeRepository;

        this.barberServiceRepository =
            barberServiceRepository;

        this.userRepository =
            userRepository;

        this.appointmentRepository =
            appointmentRepository;

        this.employeeNotificationService =
            employeeNotificationService;
    }

    // ==========================================
    // MEVCUT ISLETME SAHIBINI GETIR
    // ==========================================

    private User getCurrentOwner(String email) {

        User user = userRepository.findByEmail(email)

            .orElseThrow(() ->

                new UnauthorizedException(

                    "USER_NOT_FOUND",

                    "Kullanici bulunamadi"));

        if (!"BARBER_OWNER".equals(user.getRole())) {

            throw new ForbiddenException(

                "OWNER_ROLE_REQUIRED",

                "Bu islem icin isletme sahibi olmalisiniz");
        }

        return user;
    }

    // ==========================================
    // ISLETMEYE AIT CALISANI GETIR
    // ==========================================

    private Employee getOwnedEmployee(

            Long employeeId,

            Long ownerId) {

        return employeeRepository

            .findByIdAndBarberShopOwnerId(

                employeeId,

                ownerId)

            .orElseThrow(() ->

                new ResourceNotFoundException(

                    "EMPLOYEE_NOT_FOUND",

                    "Calisan bulunamadi"));
    }

    // ==========================================
    // ISLETMEYE AIT HIZMETI GETIR
    // ==========================================

    private BarberService getOwnedService(

            Long serviceId,

            Long ownerId) {

        return barberServiceRepository

            .findByIdAndBarberShopOwnerId(

                serviceId,

                ownerId)

            .orElseThrow(() ->

                new ResourceNotFoundException(

                    "SERVICE_NOT_FOUND",

                    "Hizmet bulunamadi"));
    }

    // ==========================================
    // CALISANI KILITLE
    // ==========================================

    private Employee lockOwnedEmployee(

            Long employeeId,

            Long ownerId) {

        return employeeRepository

            .findOwnedEmployeeForUpdate(

                employeeId,

                ownerId)

            .orElseThrow(() ->

                new ResourceNotFoundException(

                    "EMPLOYEE_NOT_FOUND",

                    "Calisan bulunamadi"));
    }

    // ==========================================
    // HIZMETI KILITLE
    // ==========================================

    private BarberService lockOwnedService(

            Long serviceId,

            Long ownerId) {

        return barberServiceRepository

            .findOwnedServiceForUpdate(

                serviceId,

                ownerId)

            .orElseThrow(() ->

                new ResourceNotFoundException(

                    "SERVICE_NOT_FOUND",

                    "Hizmet bulunamadi"));
    }

    // ==========================================
    // ID KONTROLU
    // ==========================================

    private void validateIds(

            Long employeeId,

            Long serviceId) {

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
    }

    // ==========================================
    // AYNI ISLETME KONTROLU
    // ==========================================

    private void validateSameShop(

            Employee employee,

            BarberService service) {

        if (!employee.getBarberShop().getId()

                .equals(service.getBarberShop().getId())) {

            throw new BadRequestException(

                "DIFFERENT_BARBER_SHOPS",

                "Calisan ve hizmet ayni isletmeye ait olmalidir");
        }
    }

    // ==========================================
    // AKTIFLIK KONTROLU
    // ==========================================

    private void validateActive(

            Employee employee,

            BarberService service) {

        if (!employee.isActive()) {

            throw new BadRequestException(

                "EMPLOYEE_INACTIVE",

                "Pasif calisana hizmet atanamaz");
        }

        if (!service.isActive()) {

            throw new BadRequestException(

                "SERVICE_INACTIVE",

                "Pasif hizmet calisana atanamaz");
        }
    }

    // ==========================================
    // AKTIF RANDEVULARI KONTROL ET
    // ==========================================

    private void checkActiveAppointments(

            Long employeeId,

            Long serviceId) {

        LocalDateTime now =

            LocalDateTime.now(ZONE_ID);

        List<Appointment> activeAppointments =

            appointmentRepository

                .findActiveFutureAppointmentsByEmployeeAndService(

                    employeeId,

                    serviceId,

                    now,

                    BLOCKING_STATUSES,

                    AppointmentStatus.IN_PROGRESS);

        if (!activeAppointments.isEmpty()) {

            throw new ConflictException(

                "ACTIVE_APPOINTMENTS_EXIST",

                "Bu calisan ve hizmete ait "

                    + activeAppointments.size()

                    + " aktif randevu bulunuyor. "

                    + "Hizmet eslestirmesi kaldirilamaz");
        }
    }

    // ==========================================
    // CALISANA HIZMET ATA
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EmployeeServiceAssignmentResponse assignService(

            Long employeeId,

            Long serviceId,

            String email) {

        validateIds(employeeId, serviceId);

        User owner = getCurrentOwner(email);

        Employee employee = lockOwnedEmployee(

            employeeId,

            owner.getId());

        BarberService service = lockOwnedService(

            serviceId,

            owner.getId());

        validateSameShop(employee, service);

        validateActive(employee, service);

        boolean exists =

            assignmentRepository

                .existsByEmployeeIdAndServiceId(

                    employeeId,

                    serviceId);

        if (exists) {

            throw new ConflictException(

                "ASSIGNMENT_ALREADY_EXISTS",

                "Bu hizmet calisana zaten atanmis");
        }

        EmployeeServiceAssignment assignment =

            new EmployeeServiceAssignment();

        assignment.setEmployee(employee);

        assignment.setService(service);

        EmployeeServiceAssignment savedAssignment =

            assignmentRepository

                .saveAndFlush(assignment);

        // Hizmet basariyla atandi.
        // Uygun calisan hesabina bildirim gonder.

        employeeNotificationService

            .notifyServiceAssigned(

                employee,

                service);

        return new EmployeeServiceAssignmentResponse(

            savedAssignment);
    }

    // ==========================================
    // CALISANIN HIZMETLERINI LISTELE
    // ==========================================

    @Transactional(readOnly = true)
    public List<EmployeeServiceAssignmentResponse>

            getEmployeeServices(

                Long employeeId,

                String email) {

        User owner = getCurrentOwner(email);

        Employee employee = getOwnedEmployee(

            employeeId,

            owner.getId());

        return assignmentRepository

            .findByEmployeeId(employee.getId())

            .stream()

            .map(EmployeeServiceAssignmentResponse::new)

            .toList();
    }

    // ==========================================
    // HIZMETI VEREN CALISANLARI LISTELE
    // ==========================================

    @Transactional(readOnly = true)
    public List<EmployeeServiceAssignmentResponse>

            getServiceEmployees(

                Long serviceId,

                String email) {

        User owner = getCurrentOwner(email);

        BarberService service = getOwnedService(

            serviceId,

            owner.getId());

        return assignmentRepository

            .findByServiceId(service.getId())

            .stream()

            .map(EmployeeServiceAssignmentResponse::new)

            .toList();
    }

    // ==========================================
    // HIZMET ESLESTIRMESINI KALDIR
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void removeService(

            Long employeeId,

            Long serviceId,

            String email) {

        validateIds(employeeId, serviceId);

        User owner = getCurrentOwner(email);

        Employee employee = lockOwnedEmployee(

            employeeId,

            owner.getId());

        BarberService service = lockOwnedService(

            serviceId,

            owner.getId());

        validateSameShop(employee, service);

        EmployeeServiceAssignment assignment =

            assignmentRepository

                .findByEmployeeIdAndServiceId(

                    employeeId,

                    serviceId)

                .orElseThrow(() ->

                    new ResourceNotFoundException(

                        "ASSIGNMENT_NOT_FOUND",

                        "Hizmet eslestirmesi bulunamadi"));

        checkActiveAppointments(

            employeeId,

            serviceId);

        assignmentRepository.delete(assignment);

        assignmentRepository.flush();

        // Hizmet eslestirmesi basariyla kaldirildi.
        // Uygun calisan hesabina bildirim gonder.

        employeeNotificationService

            .notifyServiceRemoved(

                employee,

                service);
    }
}