package com.berberapp.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.berberapp.config.AppointmentAutomationProperties;
import com.berberapp.dto.AppointmentAutomationResult;
import com.berberapp.enums.AppointmentStatus;
import com.berberapp.repository.AppointmentRepository;

@Service
public class AppointmentAutomationService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    AppointmentAutomationService.class);

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private final AppointmentRepository
            appointmentRepository;

    private final AppointmentAutomationTransactionService
            transactionService;

    private final AppointmentAutomationProperties
            properties;

    public AppointmentAutomationService(
            AppointmentRepository appointmentRepository,
            AppointmentAutomationTransactionService
                    transactionService,
            AppointmentAutomationProperties properties) {

        this.appointmentRepository =
                appointmentRepository;

        this.transactionService =
                transactionService;

        this.properties = properties;
    }

    // ==========================================
    // MAIN AUTOMATION METHOD
    // ==========================================

    public AppointmentAutomationResult
            processExpiredAppointments() {

        return processExpiredAppointments(
                LocalDateTime.now(ZONE_ID));
    }

    // ==========================================
    // TIME BASED AUTOMATION METHOD
    // ==========================================

    public AppointmentAutomationResult
            processExpiredAppointments(
                    LocalDateTime now) {

        if (now == null) {

            throw new IllegalArgumentException(
                    "Automation time cannot be null");
        }

        int cancelledAppointments = 0;

        int noShowAppointments = 0;

        int skippedAppointments = 0;

        int failedAppointments = 0;

        Pageable pageable = PageRequest.of(
                0,
                properties.getBatchSize());

        // ======================================
        // 1. EXPIRED PENDING APPOINTMENTS
        // ======================================

        List<Long> expiredPendingIds =
                appointmentRepository
                        .findExpiredPendingAppointmentIds(
                                AppointmentStatus.PENDING,
                                now,
                                pageable);

        for (Long appointmentId : expiredPendingIds) {

            try {

                boolean updated =
                        transactionService
                                .cancelExpiredPendingAppointment(
                                        appointmentId,
                                        now);

                if (updated) {

                    cancelledAppointments++;

                } else {

                    skippedAppointments++;
                }

            } catch (RuntimeException exception) {

                failedAppointments++;

                logger.error(
                        "Automatic cancellation failed. "
                        + "Appointment ID: {}",
                        appointmentId,
                        exception);
            }
        }

        // ======================================
        // 2. EXPIRED CONFIRMED APPOINTMENTS
        // ======================================

        List<Long> expiredConfirmedIds =
                appointmentRepository
                        .findExpiredConfirmedAppointmentIds(
                                AppointmentStatus.CONFIRMED,
                                now,
                                pageable);

        for (Long appointmentId : expiredConfirmedIds) {

            try {

                boolean updated =
                        transactionService
                                .markExpiredConfirmedAppointmentAsNoShow(
                                        appointmentId,
                                        now);

                if (updated) {

                    noShowAppointments++;

                } else {

                    skippedAppointments++;
                }

            } catch (RuntimeException exception) {

                failedAppointments++;

                logger.error(
                        "Automatic NO_SHOW operation failed. "
                        + "Appointment ID: {}",
                        appointmentId,
                        exception);
            }
        }

        // ======================================
        // 3. COUNT OVERDUE APPOINTMENTS
        // ======================================

        long overdueAppointments =
                appointmentRepository
                        .countOverdueAppointments(
                                AppointmentStatus.IN_PROGRESS,
                                now);

        // ======================================
        // 4. RETURN AUTOMATION RESULT
        // ======================================

        return new AppointmentAutomationResult(
                cancelledAppointments,
                noShowAppointments,
                overdueAppointments,
                skippedAppointments,
                failedAppointments);
    }
}