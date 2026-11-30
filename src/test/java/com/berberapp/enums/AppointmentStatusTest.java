
package com.berberapp.enums;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;

import org.junit.jupiter.api.Test;

class AppointmentStatusTest {

    // PENDING testleri

    @Test
    void pendingCanTransitionToConfirmed() {

        assertTrue(
            AppointmentStatus.PENDING
                .canTransitionTo(
                    AppointmentStatus.CONFIRMED)
        );
    }

    @Test
    void pendingCanTransitionToRejected() {

        assertTrue(
            AppointmentStatus.PENDING
                .canTransitionTo(
                    AppointmentStatus.REJECTED)
        );
    }

    @Test
    void pendingCanTransitionToCancelled() {

        assertTrue(
            AppointmentStatus.PENDING
                .canTransitionTo(
                    AppointmentStatus.CANCELLED)
        );
    }

    @Test
    void pendingCannotTransitionToCompleted() {

        assertFalse(
            AppointmentStatus.PENDING
                .canTransitionTo(
                    AppointmentStatus.COMPLETED)
        );
    }

    // CONFIRMED testleri

    @Test
    void confirmedCanTransitionToInProgress() {

        assertTrue(
            AppointmentStatus.CONFIRMED
                .canTransitionTo(
                    AppointmentStatus.IN_PROGRESS)
        );
    }

    @Test
    void confirmedCanTransitionToCancelled() {

        assertTrue(
            AppointmentStatus.CONFIRMED
                .canTransitionTo(
                    AppointmentStatus.CANCELLED)
        );
    }

    @Test
    void confirmedCanTransitionToNoShow() {

        assertTrue(
            AppointmentStatus.CONFIRMED
                .canTransitionTo(
                    AppointmentStatus.NO_SHOW)
        );
    }

    @Test
    void confirmedCannotTransitionToPending() {

        assertFalse(
            AppointmentStatus.CONFIRMED
                .canTransitionTo(
                    AppointmentStatus.PENDING)
        );
    }

    // IN_PROGRESS testleri

    @Test
    void inProgressCanTransitionToCompleted() {

        assertTrue(
            AppointmentStatus.IN_PROGRESS
                .canTransitionTo(
                    AppointmentStatus.COMPLETED)
        );
    }

    @Test
    void inProgressCannotTransitionToCancelled() {

        assertFalse(
            AppointmentStatus.IN_PROGRESS
                .canTransitionTo(
                    AppointmentStatus.CANCELLED)
        );
    }

    // Son durum testleri

    @Test
    void completedHasNoAllowedTransitions() {

        assertTrue(
            AppointmentStatus.COMPLETED
                .allowedTransitions()
                .isEmpty()
        );
    }

    @Test
    void cancelledHasNoAllowedTransitions() {

        assertTrue(
            AppointmentStatus.CANCELLED
                .allowedTransitions()
                .isEmpty()
        );
    }

    @Test
    void rejectedHasNoAllowedTransitions() {

        assertTrue(
            AppointmentStatus.REJECTED
                .allowedTransitions()
                .isEmpty()
        );
    }

    @Test
    void noShowHasNoAllowedTransitions() {

        assertTrue(
            AppointmentStatus.NO_SHOW
                .allowedTransitions()
                .isEmpty()
        );
    }

    // Randevu saatini bloke eden durumlar

    @Test
    void blockingStatusesShouldBeCorrect() {

        Set<AppointmentStatus> expected = Set.of(
            AppointmentStatus.PENDING,
            AppointmentStatus.CONFIRMED,
            AppointmentStatus.IN_PROGRESS
        );

        assertEquals(
            expected,
            AppointmentStatus.blockingStatuses()
        );
    }
}
