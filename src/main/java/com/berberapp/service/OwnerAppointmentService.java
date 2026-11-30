
package com.berberapp.service;

import java.math.BigDecimal;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.AppointmentResponse;
import com.berberapp.dto.AppointmentSummaryResponse;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class OwnerAppointmentService {

    private final AppointmentRepository
        appointmentRepository;

    private final BarberShopRepository
        barberShopRepository;

    private final EmployeeRepository
        employeeRepository;

    private final UserRepository
        userRepository;

    private static final int MAX_DATE_RANGE_DAYS = 31;

    private static final Set<AppointmentStatus>
        REVENUE_STATUSES = EnumSet.of(

            AppointmentStatus.PENDING,

            AppointmentStatus.CONFIRMED,

            AppointmentStatus.IN_PROGRESS,

            AppointmentStatus.COMPLETED
        );

    public OwnerAppointmentService(
            AppointmentRepository appointmentRepository,
            BarberShopRepository barberShopRepository,
            EmployeeRepository employeeRepository,
            UserRepository userRepository) {

        this.appointmentRepository =
            appointmentRepository;

        this.barberShopRepository =
            barberShopRepository;

        this.employeeRepository =
            employeeRepository;

        this.userRepository =
            userRepository;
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
    // ISLETME SAHIPLIGINI KONTROL ET
    // ==========================================

    private BarberShop getOwnedShop(
            Long shopId,
            Long ownerId) {

        return barberShopRepository
            .findByIdAndOwnerId(
                shopId,
                ownerId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "SHOP_NOT_FOUND",
                    "Isletme bulunamadi"));
    }

    // ==========================================
    // TARIH ARALIGINI DOGRULA
    // ==========================================

    private void validateDateRange(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate == null || endDate == null) {

            throw new BadRequestException(
                "INVALID_DATE_RANGE",
                "Baslangic ve bitis tarihi zorunludur");
        }

        if (endDate.isBefore(startDate)) {

            throw new BadRequestException(
                "INVALID_DATE_RANGE",
                "Bitis tarihi baslangic tarihinden once olamaz");
        }

        long days = ChronoUnit.DAYS.between(
            startDate,
            endDate) + 1;

        if (days > MAX_DATE_RANGE_DAYS) {

            throw new BadRequestException(
                "DATE_RANGE_TOO_LARGE",
                "En fazla 31 gunluk randevu sorgulanabilir");
        }
    }

    // ==========================================
    // CALISAN FILTRESINI DOGRULA
    // ==========================================

    private void validateEmployee(
            Long employeeId,
            Long shopId) {

        // Calisan filtresi zorunlu degildir.

        if (employeeId == null) {
            return;
        }

        employeeRepository
            .findByIdAndBarberShopId(
                employeeId,
                shopId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "EMPLOYEE_NOT_FOUND",
                    "Calisan bu isletmede bulunamadi"));
    }

    // ==========================================
    // RANDEVULARI LISTELE VE FILTRELE
    // ==========================================

    public List<AppointmentResponse> getAppointments(
            Long shopId,
            LocalDate startDate,
            LocalDate endDate,
            Long employeeId,
            AppointmentStatus status,
            String email) {

        User owner =
            getCurrentOwner(email);

        getOwnedShop(
            shopId,
            owner.getId());

        validateDateRange(
            startDate,
            endDate);

        validateEmployee(
            employeeId,
            shopId);

        LocalDateTime startDateTime =
            startDate.atStartOfDay();

        LocalDateTime endDateTime =
            endDate.plusDays(1).atStartOfDay();

        return appointmentRepository
            .findFilteredAppointments(
                shopId,
                startDateTime,
                endDateTime,
                employeeId,
                status)
            .stream()
            .map(AppointmentResponse::new)
            .toList();
    }

    // ==========================================
    // RANDEVU DETAYINI GETIR
    // ==========================================

    public AppointmentResponse getAppointmentById(
            Long appointmentId,
            String email) {

        User owner =
            getCurrentOwner(email);

        Appointment appointment =
            appointmentRepository
                .findByIdAndBarberShopOwnerId(
                    appointmentId,
                    owner.getId())
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "APPOINTMENT_NOT_FOUND",
                        "Randevu bulunamadi"));

        return new AppointmentResponse(
            appointment);
    }

    // ==========================================
    // BELIRLI DURUMDAKI RANDEVULARI SAY
    // ==========================================

    private long countByStatus(
            List<Appointment> appointments,
            AppointmentStatus status) {

        return appointments.stream()
            .filter(appointment ->
                appointment.getStatus() == status)
            .count();
    }

    // ==========================================
    // BEKLENEN GELIRI HESAPLA
    // ==========================================

    private BigDecimal calculateExpectedRevenue(
            List<Appointment> appointments) {

        return appointments.stream()

            .filter(appointment ->
                REVENUE_STATUSES.contains(
                    appointment.getStatus()))

            .map(Appointment::getTotalPrice)

            .reduce(
                BigDecimal.ZERO,
                BigDecimal::add);
    }

    // ==========================================
    // TAMAMLANAN HIZMET GELIRINI HESAPLA
    // ==========================================

    private BigDecimal calculateCompletedRevenue(
            List<Appointment> appointments) {

        return appointments.stream()

            .filter(appointment ->
                appointment.getStatus()
                    == AppointmentStatus.COMPLETED)

            .map(Appointment::getTotalPrice)

            .reduce(
                BigDecimal.ZERO,
                BigDecimal::add);
    }

    // ==========================================
    // GUNLUK RANDEVU OZETINI GETIR
    // ==========================================

    public AppointmentSummaryResponse getDailySummary(
            Long shopId,
            LocalDate date,
            String email) {

        User owner =
            getCurrentOwner(email);

        getOwnedShop(
            shopId,
            owner.getId());

        if (date == null) {

            throw new BadRequestException(
                "INVALID_DATE",
                "Ozet tarihi zorunludur");
        }

        LocalDateTime startDateTime =
            date.atStartOfDay();

        LocalDateTime endDateTime =
            date.plusDays(1).atStartOfDay();

        List<Appointment> appointments =
            appointmentRepository
                .findFilteredAppointments(
                    shopId,
                    startDateTime,
                    endDateTime,
                    null,
                    null);

        int totalAppointments =
            appointments.size();

        int pendingAppointments =
            (int) countByStatus(
                appointments,
                AppointmentStatus.PENDING);

        int confirmedAppointments =
            (int) countByStatus(
                appointments,
                AppointmentStatus.CONFIRMED);

        int inProgressAppointments =
            (int) countByStatus(
                appointments,
                AppointmentStatus.IN_PROGRESS);

        int completedAppointments =
            (int) countByStatus(
                appointments,
                AppointmentStatus.COMPLETED);

        int cancelledAppointments =
            (int) countByStatus(
                appointments,
                AppointmentStatus.CANCELLED);

        int rejectedAppointments =
            (int) countByStatus(
                appointments,
                AppointmentStatus.REJECTED);

        int noShowAppointments =
            (int) countByStatus(
                appointments,
                AppointmentStatus.NO_SHOW);

        BigDecimal expectedRevenue =
            calculateExpectedRevenue(
                appointments);

        BigDecimal completedRevenue =
            calculateCompletedRevenue(
                appointments);

        return new AppointmentSummaryResponse(

            shopId,

            date,

            totalAppointments,

            pendingAppointments,

            confirmedAppointments,

            inProgressAppointments,

            completedAppointments,

            cancelledAppointments,

            rejectedAppointments,

            noShowAppointments,

            expectedRevenue,

            completedRevenue
        );
    }
}
