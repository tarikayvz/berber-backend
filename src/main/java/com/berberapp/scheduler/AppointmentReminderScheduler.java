package com.berberapp.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.springframework.scheduling.annotation.Scheduled;

import org.springframework.stereotype.Component;

import com.berberapp.config.AppointmentReminderProperties;

import com.berberapp.service.AppointmentReminderService;

import com.berberapp.service.AppointmentReminderService.ReminderResult;

@Component
@ConditionalOnProperty(
    name = "app.scheduling.reminder.enabled",
    havingValue = "true",
    matchIfMissing = true
)
public class AppointmentReminderScheduler {

    // ==========================================
    // LOGGER
    // ==========================================

    private static final Logger logger =
            LoggerFactory.getLogger(
                AppointmentReminderScheduler.class);

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final AppointmentReminderService
            reminderService;

    private final AppointmentReminderProperties
            properties;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AppointmentReminderScheduler(

            AppointmentReminderService reminderService,

            AppointmentReminderProperties properties) {

        this.reminderService =
                reminderService;

        this.properties =
                properties;
    }

    // ==========================================
    // SCHEDULED TASK
    // ==========================================

    @Scheduled(

        fixedDelayString =
            "${app.scheduling.reminder.fixed-delay:60000}",

        initialDelayString =
            "${app.scheduling.reminder.initial-delay:15000}"
    )
    public void processAppointmentReminders() {

        if (!properties.isEnabled()) {

            return;
        }

        long startedAt =
                System.nanoTime();

        logger.debug(
            "Randevu hatirlatma islemi baslatildi");

        try {

            ReminderResult result =
                    reminderService.processReminders();

            long durationMs =
                    (System.nanoTime() - startedAt)
                    / 1_000_000;

            logResult(result, durationMs);

        } catch (RuntimeException exception) {

            logger.error(

                "Randevu hatirlatma islemi basarisiz",

                exception);
        }
    }

    // ==========================================
    // LOG RESULT
    // ==========================================

    private void logResult(

            ReminderResult result,

            long durationMs) {

        String message =
                "Randevu hatirlatma sonucu: "
                + "scanned={}, created={}, "
                + "skipped={}, failed={}, duration={}ms";

        if (result.failed() > 0) {

            logger.warn(

                message,

                result.scanned(),

                result.created(),

                result.skipped(),

                result.failed(),

                durationMs);

        } else if (result.scanned() > 0) {

            logger.info(

                message,

                result.scanned(),

                result.created(),

                result.skipped(),

                result.failed(),

                durationMs);

        } else {

            logger.debug(

                message,

                result.scanned(),

                result.created(),

                result.skipped(),

                result.failed(),

                durationMs);
        }
    }
}