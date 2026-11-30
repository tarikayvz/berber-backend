package com.berberapp.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;

import com.berberapp.config.AppointmentReminderProperties;

import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.NotificationReferenceType;
import com.berberapp.enums.NotificationType;

import com.berberapp.repository.AppointmentRepository;

@Service
public class AppointmentReminderService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final Logger logger =
            LoggerFactory.getLogger(
                AppointmentReminderService.class);

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final AppointmentRepository
            appointmentRepository;

    private final AppointmentReminderTransactionService
            transactionService;

    private final AppointmentReminderProperties
            properties;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AppointmentReminderService(

            AppointmentRepository appointmentRepository,

            AppointmentReminderTransactionService
                    transactionService,

            AppointmentReminderProperties properties) {

        this.appointmentRepository =
                appointmentRepository;

        this.transactionService =
                transactionService;

        this.properties =
                properties;
    }

    // ==========================================
    // PROCESS APPOINTMENT REMINDERS
    // ==========================================

    public ReminderResult processReminders() {

        LocalDateTime now =
                LocalDateTime.now(ZONE_ID);

        LocalDateTime reminderUntil =
                now.plusMinutes(
                    properties.getMinutesBefore());

        Pageable pageable =
                PageRequest.of(
                    0,
                    properties.getBatchSize());

        List<Long> appointmentIds =
                appointmentRepository
                    .findAppointmentsRequiringReminder(

                        AppointmentStatus.CONFIRMED,

                        now,

                        reminderUntil,

                        NotificationReferenceType.APPOINTMENT,

                        NotificationType.APPOINTMENT_REMINDER,

                        pageable);

        int created = 0;

        int skipped = 0;

        int failed = 0;

        for (Long appointmentId : appointmentIds) {

            try {

                boolean notificationCreated =
                        transactionService
                            .createReminder(
                                appointmentId);

                if (notificationCreated) {

                    created++;

                } else {

                    skipped++;
                }

            } catch (RuntimeException exception) {

                failed++;

                logger.error(

                    "Randevu hatirlatmasi olusturulamadi. "
                    + "Appointment ID: {}",

                    appointmentId,

                    exception);
            }
        }

        return new ReminderResult(

                appointmentIds.size(),

                created,

                skipped,

                failed);
    }

    // ==========================================
    // REMINDER RESULT
    // ==========================================

    public record ReminderResult(

            int scanned,

            int created,

            int skipped,

            int failed) {

    }
}