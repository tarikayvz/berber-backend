package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Method;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.scheduling.annotation.Scheduled;

import com.berberapp.dto.AppointmentAutomationResult;
import com.berberapp.service.AppointmentAutomationService;
import com.berberapp.scheduler.AppointmentScheduler;

@ExtendWith(MockitoExtension.class)
class AppointmentSchedulerTest {

    @Mock
    private AppointmentAutomationService
            appointmentAutomationService;

    @InjectMocks
    private AppointmentScheduler appointmentScheduler;

    private AppointmentAutomationResult emptyResult;

    // ==========================================
    // TEST FIXTURE
    // ==========================================

    @BeforeEach
    void setUp() {

        emptyResult =
                new AppointmentAutomationResult(
                        0,
                        0,
                        0L,
                        0,
                        0);
    }

    // ==========================================
    // TEST 1
    // SERVICE INVOCATION
    // ==========================================

    @Test
    void shouldCallAppointmentAutomationService() {

        when(appointmentAutomationService
                .processExpiredAppointments())
                .thenReturn(emptyResult);

        appointmentScheduler.processAppointments();

        verify(
                appointmentAutomationService,
                times(1))
                .processExpiredAppointments();

        verifyNoMoreInteractions(
                appointmentAutomationService);
    }

    // ==========================================
    // TEST 2
    // CANCELLED APPOINTMENTS
    // ==========================================

    @Test
    void shouldHandleCancelledAppointments() {

        AppointmentAutomationResult result =
                new AppointmentAutomationResult(
                        5,
                        0,
                        0L,
                        0,
                        0);

        when(appointmentAutomationService
                .processExpiredAppointments())
                .thenReturn(result);

        assertDoesNotThrow(
                () -> appointmentScheduler
                        .processAppointments());

        verify(appointmentAutomationService)
                .processExpiredAppointments();
    }

    // ==========================================
    // TEST 3
    // NO_SHOW APPOINTMENTS
    // ==========================================

    @Test
    void shouldHandleNoShowAppointments() {

        AppointmentAutomationResult result =
                new AppointmentAutomationResult(
                        0,
                        3,
                        0L,
                        0,
                        0);

        when(appointmentAutomationService
                .processExpiredAppointments())
                .thenReturn(result);

        assertDoesNotThrow(
                () -> appointmentScheduler
                        .processAppointments());

        verify(appointmentAutomationService)
                .processExpiredAppointments();
    }

    // ==========================================
    // TEST 4
    // OVERDUE APPOINTMENTS
    // ==========================================

    @Test
    void shouldHandleOverdueAppointments() {

        AppointmentAutomationResult result =
                new AppointmentAutomationResult(
                        0,
                        0,
                        150L,
                        0,
                        0);

        when(appointmentAutomationService
                .processExpiredAppointments())
                .thenReturn(result);

        assertDoesNotThrow(
                () -> appointmentScheduler
                        .processAppointments());

        verify(appointmentAutomationService)
                .processExpiredAppointments();
    }

    // ==========================================
    // TEST 5
    // SKIPPED APPOINTMENTS
    // ==========================================

    @Test
    void shouldHandleSkippedAppointments() {

        AppointmentAutomationResult result =
                new AppointmentAutomationResult(
                        0,
                        0,
                        0L,
                        4,
                        0);

        when(appointmentAutomationService
                .processExpiredAppointments())
                .thenReturn(result);

        assertDoesNotThrow(
                () -> appointmentScheduler
                        .processAppointments());

        verify(appointmentAutomationService)
                .processExpiredAppointments();
    }

    // ==========================================
    // TEST 6
    // EMPTY RESULT
    // ==========================================

    @Test
    void shouldHandleEmptyAutomationResult() {

        when(appointmentAutomationService
                .processExpiredAppointments())
                .thenReturn(emptyResult);

        assertDoesNotThrow(
                () -> appointmentScheduler
                        .processAppointments());

        verify(appointmentAutomationService)
                .processExpiredAppointments();
    }

    // ==========================================
    // TEST 7
    // FAILED APPOINTMENTS
    // ==========================================

    @Test
    void shouldHandleFailedAppointments() {

        AppointmentAutomationResult result =
                new AppointmentAutomationResult(
                        3,
                        2,
                        1L,
                        1,
                        2);

        when(appointmentAutomationService
                .processExpiredAppointments())
                .thenReturn(result);

        assertDoesNotThrow(
                () -> appointmentScheduler
                        .processAppointments());

        verify(appointmentAutomationService)
                .processExpiredAppointments();
    }

    // ==========================================
    // TEST 8
    // EXCEPTION HANDLING
    // ==========================================

    @Test
    void shouldCatchAutomationServiceException() {

        when(appointmentAutomationService
                .processExpiredAppointments())
                .thenThrow(
                        new IllegalStateException(
                                "Simulated database failure"));

        assertDoesNotThrow(
                () -> appointmentScheduler
                        .processAppointments());

        verify(
                appointmentAutomationService,
                times(1))
                .processExpiredAppointments();
    }

    // ==========================================
    // TEST 9
    // RECOVERY AFTER FAILURE
    // ==========================================

    @Test
    void shouldContinueWorkingAfterPreviousFailure() {

        AppointmentAutomationResult successfulResult =
                new AppointmentAutomationResult(
                        2,
                        1,
                        0L,
                        0,
                        0);

        when(appointmentAutomationService
                .processExpiredAppointments())

                .thenThrow(
                        new IllegalStateException(
                                "Temporary database failure"))

                .thenReturn(successfulResult);

        // First execution: failure

        assertDoesNotThrow(
                () -> appointmentScheduler
                        .processAppointments());

        // Second execution: success

        assertDoesNotThrow(
                () -> appointmentScheduler
                        .processAppointments());

        verify(
                appointmentAutomationService,
                times(2))
                .processExpiredAppointments();

        verifyNoMoreInteractions(
                appointmentAutomationService);
    }

    // ==========================================
    // TEST 10
    // MULTIPLE EXECUTIONS
    // ==========================================

    @Test
    void shouldCallServiceOnceForEachSchedulerExecution() {

        when(appointmentAutomationService
                .processExpiredAppointments())
                .thenReturn(emptyResult);

        for (int i = 0; i < 5; i++) {

            appointmentScheduler
                    .processAppointments();
        }

        verify(
                appointmentAutomationService,
                times(5))
                .processExpiredAppointments();

        verifyNoMoreInteractions(
                appointmentAutomationService);
    }

    // ==========================================
    // TEST 11
    // FIXED DELAY CONFIGURATION
    // ==========================================

    @Test
    void shouldUseConfiguredFixedDelay()
            throws NoSuchMethodException {

        Method method =
                AppointmentScheduler.class
                        .getDeclaredMethod(
                                "processAppointments");

        Scheduled scheduled =
                method.getAnnotation(
                        Scheduled.class);

        assertNotNull(scheduled);

        assertEquals(
                "${app.scheduling.appointment.fixed-delay:60000}",
                scheduled.fixedDelayString());

        assertEquals(
                "",
                scheduled.fixedRateString());

        assertEquals(
                "",
                scheduled.cron());
    }

    // ==========================================
    // TEST 12
    // INITIAL DELAY CONFIGURATION
    // ==========================================

    @Test
    void shouldUseConfiguredInitialDelay()
            throws NoSuchMethodException {

        Method method =
                AppointmentScheduler.class
                        .getDeclaredMethod(
                                "processAppointments");

        Scheduled scheduled =
                method.getAnnotation(
                        Scheduled.class);

        assertNotNull(scheduled);

        assertEquals(
                "${app.scheduling.appointment.initial-delay:10000}",
                scheduled.initialDelayString());
    }
}