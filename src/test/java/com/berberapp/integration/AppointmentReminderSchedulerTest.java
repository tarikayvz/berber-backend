package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Method;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.scheduling.annotation.Scheduled;

import com.berberapp.config.AppointmentReminderProperties;
import com.berberapp.scheduler.AppointmentReminderScheduler;
import com.berberapp.service.AppointmentReminderService;
import com.berberapp.service.AppointmentReminderService.ReminderResult;

@ExtendWith(MockitoExtension.class)
class AppointmentReminderSchedulerTest {

    @Mock
    private AppointmentReminderService reminderService;

    private AppointmentReminderProperties properties;

    private AppointmentReminderScheduler scheduler;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        properties = new AppointmentReminderProperties();

        properties.setEnabled(true);
        properties.setMinutesBefore(60);
        properties.setFixedDelay(60000);
        properties.setInitialDelay(15000);
        properties.setBatchSize(100);
        properties.setLockTimeout(5000);

        scheduler = new AppointmentReminderScheduler(
            reminderService,
            properties
        );
    }

    // ==========================================
    // TEST 1: ENABLED SCHEDULER
    // ==========================================

    @Test
    void shouldCallReminderServiceWhenSchedulerEnabled() {

        properties.setEnabled(true);

        when(reminderService.processReminders())
            .thenReturn(new ReminderResult(1, 1, 0, 0));

        assertDoesNotThrow(
            scheduler::processAppointmentReminders);

        verify(reminderService, times(1))
            .processReminders();

        verifyNoMoreInteractions(reminderService);
    }

    // ==========================================
    // TEST 2: DISABLED SCHEDULER
    // ==========================================

    @Test
    void shouldNotCallReminderServiceWhenSchedulerDisabled() {

        properties.setEnabled(false);

        assertDoesNotThrow(
            scheduler::processAppointmentReminders);

        verifyNoInteractions(reminderService);
    }

    // ==========================================
    // TEST 3: EMPTY RESULT
    // ==========================================

    @Test
    void shouldHandleEmptyReminderResult() {

        ReminderResult result =
            new ReminderResult(0, 0, 0, 0);

        when(reminderService.processReminders())
            .thenReturn(result);

        assertDoesNotThrow(
            scheduler::processAppointmentReminders);

        verify(reminderService, times(1))
            .processReminders();

        verifyNoMoreInteractions(reminderService);
    }

    // ==========================================
    // TEST 4: SINGLE REMINDER
    // ==========================================

    @Test
    void shouldHandleSingleCreatedReminder() {

        ReminderResult result =
            new ReminderResult(1, 1, 0, 0);

        when(reminderService.processReminders())
            .thenReturn(result);

        assertDoesNotThrow(
            scheduler::processAppointmentReminders);

        verify(reminderService, times(1))
            .processReminders();

        verifyNoMoreInteractions(reminderService);
    }

    // ==========================================
    // TEST 5: MULTIPLE REMINDERS
    // ==========================================

    @Test
    void shouldHandleMultipleCreatedReminders() {

        ReminderResult result =
            new ReminderResult(10, 10, 0, 0);

        when(reminderService.processReminders())
            .thenReturn(result);

        assertDoesNotThrow(
            scheduler::processAppointmentReminders);

        verify(reminderService, times(1))
            .processReminders();

        verifyNoMoreInteractions(reminderService);
    }

    // ==========================================
    // TEST 6: SKIPPED APPOINTMENTS
    // ==========================================

    @Test
    void shouldHandleSkippedAppointments() {

        ReminderResult result =
            new ReminderResult(5, 0, 5, 0);

        when(reminderService.processReminders())
            .thenReturn(result);

        assertDoesNotThrow(
            scheduler::processAppointmentReminders);

        verify(reminderService, times(1))
            .processReminders();

        verifyNoMoreInteractions(reminderService);
    }

    // ==========================================
    // TEST 7: FAILED APPOINTMENTS
    // ==========================================

    @Test
    void shouldHandleFailedAppointments() {

        ReminderResult result =
            new ReminderResult(3, 0, 0, 3);

        when(reminderService.processReminders())
            .thenReturn(result);

        assertDoesNotThrow(
            scheduler::processAppointmentReminders);

        verify(reminderService, times(1))
            .processReminders();

        verifyNoMoreInteractions(reminderService);
    }

    // ==========================================
    // TEST 8: MIXED RESULT
    // ==========================================

    @Test
    void shouldHandleMixedReminderResult() {

        ReminderResult result =
            new ReminderResult(10, 6, 3, 1);

        when(reminderService.processReminders())
            .thenReturn(result);

        assertDoesNotThrow(
            scheduler::processAppointmentReminders);

        verify(reminderService, times(1))
            .processReminders();

        verifyNoMoreInteractions(reminderService);
    }

    // ==========================================
    // TEST 9: SERVICE EXCEPTION
    // ==========================================

    @Test
    void shouldCatchReminderServiceException() {

        when(reminderService.processReminders())
            .thenThrow(
                new IllegalStateException(
                    "Simulated reminder service failure"));

        assertDoesNotThrow(
            scheduler::processAppointmentReminders);

        verify(reminderService, times(1))
            .processReminders();

        verifyNoMoreInteractions(reminderService);
    }

    // ==========================================
    // TEST 10: RECOVERY AFTER FAILURE
    // ==========================================

    @Test
    void shouldContinueWorkingAfterPreviousFailure() {

        when(reminderService.processReminders())
            .thenThrow(
                new IllegalStateException(
                    "Simulated database failure"))
            .thenReturn(
                new ReminderResult(2, 2, 0, 0));

        assertDoesNotThrow(
            scheduler::processAppointmentReminders);

        assertDoesNotThrow(
            scheduler::processAppointmentReminders);

        verify(reminderService, times(2))
            .processReminders();

        verifyNoMoreInteractions(reminderService);
    }

    // ==========================================
    // TEST 11: REPEATED EXECUTIONS
    // ==========================================

    @Test
    void shouldCallReminderServiceOnEveryExecution() {

        when(reminderService.processReminders())
            .thenReturn(new ReminderResult(3, 3, 0, 0))
            .thenReturn(new ReminderResult(2, 2, 0, 0))
            .thenReturn(new ReminderResult(0, 0, 0, 0));

        assertDoesNotThrow(
            scheduler::processAppointmentReminders);

        assertDoesNotThrow(
            scheduler::processAppointmentReminders);

        assertDoesNotThrow(
            scheduler::processAppointmentReminders);

        verify(reminderService, times(3))
            .processReminders();

        verifyNoMoreInteractions(reminderService);
    }

    // ==========================================
    // TEST 12: DISABLE SCHEDULER
    // ==========================================

    @Test
    void shouldStopProcessingWhenSchedulerDisabled() {

        when(reminderService.processReminders())
            .thenReturn(new ReminderResult(1, 1, 0, 0));

        properties.setEnabled(true);

        scheduler.processAppointmentReminders();

        verify(reminderService, times(1))
            .processReminders();

        properties.setEnabled(false);

        assertDoesNotThrow(
            scheduler::processAppointmentReminders);

        assertDoesNotThrow(
            scheduler::processAppointmentReminders);

        verify(reminderService, times(1))
            .processReminders();

        verifyNoMoreInteractions(reminderService);
    }

    // ==========================================
    // TEST 13: REENABLE SCHEDULER
    // ==========================================

    @Test
    void shouldResumeProcessingWhenSchedulerReenabled() {

        when(reminderService.processReminders())
            .thenReturn(new ReminderResult(1, 1, 0, 0));

        properties.setEnabled(false);

        scheduler.processAppointmentReminders();

        verifyNoInteractions(reminderService);

        properties.setEnabled(true);

        scheduler.processAppointmentReminders();

        verify(reminderService, times(1))
            .processReminders();

        properties.setEnabled(false);

        scheduler.processAppointmentReminders();

        verify(reminderService, times(1))
            .processReminders();

        properties.setEnabled(true);

        scheduler.processAppointmentReminders();

        verify(reminderService, times(2))
            .processReminders();

        verifyNoMoreInteractions(reminderService);
    }

    // ==========================================
    // TEST 14: SCHEDULED ANNOTATION
    // ==========================================

    @Test
    void shouldHaveCorrectScheduledAnnotation()
            throws NoSuchMethodException {

        Method method =
            AppointmentReminderScheduler.class
                .getDeclaredMethod(
                    "processAppointmentReminders");

        Scheduled scheduled =
            method.getAnnotation(Scheduled.class);

        assertNotNull(
            scheduled,
            "Scheduled annotation must exist");

        assertEquals(
            "${app.scheduling.reminder.fixed-delay:60000}",
            scheduled.fixedDelayString());

        assertEquals(
            "${app.scheduling.reminder.initial-delay:15000}",
            scheduled.initialDelayString());

        assertEquals("", scheduled.cron());

        assertEquals(-1L, scheduled.fixedRate());

        assertEquals("", scheduled.fixedRateString());
    }
}