package com.berberapp.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.config.AppointmentReminderProperties;

import com.berberapp.entity.Appointment;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.repository.AppointmentRepository;

@Service
public class AppointmentReminderTransactionService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final AppointmentRepository
            appointmentRepository;

    private final AppointmentNotificationService
            appointmentNotificationService;

    private final AppointmentReminderProperties
            properties;

    private final EntityManager entityManager;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AppointmentReminderTransactionService(

            AppointmentRepository appointmentRepository,

            AppointmentNotificationService
                    appointmentNotificationService,

            AppointmentReminderProperties properties,

            EntityManager entityManager) {

        this.appointmentRepository =
                appointmentRepository;

        this.appointmentNotificationService =
                appointmentNotificationService;

        this.properties =
                properties;

        this.entityManager =
                entityManager;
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
    // CREATE REMINDER
    // ==========================================

    @Transactional(
        propagation = Propagation.REQUIRES_NEW,
        isolation = Isolation.READ_COMMITTED
    )
    public boolean createReminder(Long appointmentId) {

        if (appointmentId == null
                || appointmentId <= 0) {

            throw new IllegalArgumentException(
                    "Gecersiz randevu ID");
        }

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

        // Randevu hala onayli mi?

        if (appointment.getStatus()
                != AppointmentStatus.CONFIRMED) {

            return false;
        }

        // Kilit alindiktan sonra zamani hesapla.

        LocalDateTime now =
                LocalDateTime.now(ZONE_ID);

        LocalDateTime reminderUntil =
                now.plusMinutes(
                    properties.getMinutesBefore());

        LocalDateTime startDateTime =
                appointment.getStartDateTime();

        // Randevu baslamis veya gecmis mi?

        if (!startDateTime.isAfter(now)) {

            return false;
        }

        // Hatirlatma zamani henuz gelmedi mi?

        if (startDateTime.isAfter(reminderUntil)) {

            return false;
        }

        // Hatirlatma bildirimi olustur.

        return appointmentNotificationService
                .notifyAppointmentReminder(
                    appointment);
    }
}