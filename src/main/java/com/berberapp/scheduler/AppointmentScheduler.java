package com.berberapp.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.berberapp.dto.AppointmentAutomationResult;
import com.berberapp.service.AppointmentAutomationService;

@Component
public class AppointmentScheduler {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    AppointmentScheduler.class);

    private final AppointmentAutomationService
            appointmentAutomationService;

    public AppointmentScheduler(
            AppointmentAutomationService
                    appointmentAutomationService) {

        this.appointmentAutomationService =
                appointmentAutomationService;
    }

    @Scheduled(
            fixedDelayString =
                    "${app.scheduling.appointment.fixed-delay:60000}",

            initialDelayString =
                    "${app.scheduling.appointment.initial-delay:10000}"
    )
    public void processAppointments() {

        long startTime = System.nanoTime();

        logger.debug(
                "Appointment automation started.");

        try {

            AppointmentAutomationResult result =
                    appointmentAutomationService
                            .processExpiredAppointments();

            long duration =
                    (System.nanoTime() - startTime)
                            / 1_000_000;

            logResult(result, duration);

        } catch (RuntimeException exception) {

            long duration =
                    (System.nanoTime() - startTime)
                            / 1_000_000;

            logger.error(
                    "Appointment automation failed. "
                    + "Duration: {} ms",
                    duration,
                    exception);
        }
    }

    // ==========================================
    // LOG AUTOMATION RESULT
    // ==========================================

    private void logResult(
            AppointmentAutomationResult result,
            long duration) {

        if (result.hasFailures()) {

            logger.warn(
                    "Appointment automation completed "
                    + "with failures. "
                    + "Cancelled: {}, "
                    + "No-show: {}, "
                    + "Overdue: {}, "
                    + "Skipped: {}, "
                    + "Failed: {}, "
                    + "Duration: {} ms",

                    result.getCancelledAppointments(),
                    result.getNoShowAppointments(),
                    result.getOverdueAppointments(),
                    result.getSkippedAppointments(),
                    result.getFailedAppointments(),
                    duration
            );

            return;
        }

        if (result.hasActivity()) {

            logger.info(
                    "Appointment automation completed. "
                    + "Cancelled: {}, "
                    + "No-show: {}, "
                    + "Overdue: {}, "
                    + "Skipped: {}, "
                    + "Failed: {}, "
                    + "Duration: {} ms",

                    result.getCancelledAppointments(),
                    result.getNoShowAppointments(),
                    result.getOverdueAppointments(),
                    result.getSkippedAppointments(),
                    result.getFailedAppointments(),
                    duration
            );

            return;
        }

        logger.debug(
                "No appointments required automation. "
                + "Duration: {} ms",
                duration);
    }
}