package com.berberapp.service;

import java.time.LocalDateTime;
import java.util.Optional;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import com.berberapp.enums.AuditAction;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.config.AppointmentAutomationProperties;

import com.berberapp.entity.Appointment;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.repository.AppointmentRepository;

@Service
public class AppointmentAutomationTransactionService {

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
    // CONSTANTS
    // ==========================================

    private static final String AUTO_CANCEL_REASON =
            "Randevu baslangic saatine kadar "
            + "isletme tarafindan onaylanmadi.";

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final AppointmentRepository
            appointmentRepository;

    private final EntityManager entityManager;

    private final AppointmentAutomationProperties
            properties;

    private final AppointmentNotificationService
            appointmentNotificationService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AppointmentAutomationTransactionService(

            AppointmentRepository appointmentRepository,

            EntityManager entityManager,

            AppointmentAutomationProperties properties,

            AppointmentNotificationService
                    appointmentNotificationService) {

        this.appointmentRepository =
                appointmentRepository;

        this.entityManager =
                entityManager;

        this.properties =
                properties;

        this.appointmentNotificationService =
                appointmentNotificationService;
    }

    // ==========================================
    // LOCK TIMEOUT
    // ==========================================

    private void configureLockTimeout() {

        entityManager.createNativeQuery("""
                SELECT set_config(
                    'lock_timeout',
                    :timeout,
                    true
                )
                """)

            .setParameter(
                    "timeout",
                    properties.getLockTimeout() + "ms")

            .getSingleResult();
    }

    // ==========================================
    // PARAMETER VALIDATION
    // ==========================================

    private void validateParameters(

            Long appointmentId,

            LocalDateTime now) {

        if (appointmentId == null
                || appointmentId <= 0) {

            throw new IllegalArgumentException(
                    "Gecersiz randevu ID");
        }

        if (now == null) {

            throw new IllegalArgumentException(
                    "Zaman bilgisi zorunludur");
        }
    }

    // ==========================================
    // EXPIRED PENDING APPOINTMENT
    // ==========================================

    @Transactional(
        propagation = Propagation.REQUIRES_NEW,
        isolation = Isolation.READ_COMMITTED
    )
    public boolean cancelExpiredPendingAppointment(

            Long appointmentId,

            LocalDateTime now) {

        validateParameters(
                appointmentId,
                now);

        configureLockTimeout();

        // Randevuyu kilitle.

        Optional<Appointment> optionalAppointment =
                appointmentRepository
                    .findByIdForUpdate(appointmentId);

        if (optionalAppointment.isEmpty()) {

            return false;
        }

        Appointment appointment =
                optionalAppointment.get();

        // Kilit alindiktan sonra durumu tekrar kontrol et.

        if (appointment.getStatus()
                != AppointmentStatus.PENDING) {

            return false;
        }

        // Randevu baslangic zamani gelmis mi?

        if (appointment.getStartDateTime()
                .isAfter(now)) {

            return false;
        }

        // Durum gecisi gecerli mi?

        if (!appointment.getStatus()
                .canTransitionTo(
                    AppointmentStatus.CANCELLED)) {

            return false;
        }

        // Randevuyu iptal et.

        appointment.setStatus(
                AppointmentStatus.CANCELLED);

        appointment.setCancellationReason(
                AUTO_CANCEL_REASON);

        // Randevuyu kaydet.

        Appointment savedAppointment =
                appointmentRepository
                    .saveAndFlush(appointment);

        // ==========================================
        // YENI: MUSTERI VE ISLETMEYE BILDIRIM
        // ==========================================

        appointmentNotificationService
            .notifyAppointmentAutoCancelled(
                    savedAppointment);

        audit(null, "SYSTEM", AuditAction.APPOINTMENT_CANCELLED, "APPOINTMENT", savedAppointment.getId(), "AUTOMATIC");
        return true;
    }

    // ==========================================
    // EXPIRED CONFIRMED APPOINTMENT
    // ==========================================

    @Transactional(
        propagation = Propagation.REQUIRES_NEW,
        isolation = Isolation.READ_COMMITTED
    )
    public boolean markExpiredConfirmedAppointmentAsNoShow(

            Long appointmentId,

            LocalDateTime now) {

        validateParameters(
                appointmentId,
                now);

        configureLockTimeout();

        // Randevuyu kilitle.

        Optional<Appointment> optionalAppointment =
                appointmentRepository
                    .findByIdForUpdate(appointmentId);

        if (optionalAppointment.isEmpty()) {

            return false;
        }

        Appointment appointment =
                optionalAppointment.get();

        // Kilit alindiktan sonra durumu tekrar kontrol et.

        if (appointment.getStatus()
                != AppointmentStatus.CONFIRMED) {

            return false;
        }

        // Randevu bitis zamani gelmis mi?

        if (appointment.getEndDateTime()
                .isAfter(now)) {

            return false;
        }

        // Durum gecisi gecerli mi?

        if (!appointment.getStatus()
                .canTransitionTo(
                    AppointmentStatus.NO_SHOW)) {

            return false;
        }

        // Randevu durumunu guncelle.

        appointment.setStatus(
                AppointmentStatus.NO_SHOW);

        // Randevuyu kaydet.

        Appointment savedAppointment =
                appointmentRepository
                    .saveAndFlush(appointment);

        // ==========================================
        // YENI: MUSTERIYE NO_SHOW BILDIRIMI
        // ==========================================

        appointmentNotificationService
            .notifyAppointmentNoShow(
                    savedAppointment);

        audit(null, "SYSTEM", AuditAction.APPOINTMENT_NO_SHOW, "APPOINTMENT", savedAppointment.getId(), "AUTOMATIC");
        return true;
    }
}