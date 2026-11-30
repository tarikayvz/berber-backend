package com.berberapp.enums;

import java.util.EnumSet;
import java.util.Set;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "AppointmentStatus",
    description = """
        Represents the current lifecycle status
        of an appointment.

        Available statuses:

        - PENDING: Appointment is awaiting confirmation.

        - CONFIRMED: Appointment has been confirmed
          and is scheduled to take place.

        - IN_PROGRESS: Appointment has started
          and is currently in progress.

        - COMPLETED: Appointment has been completed.

        - CANCELLED: Appointment has been cancelled.

        - REJECTED: Appointment has been rejected.

        - NO_SHOW: Customer did not attend
          the scheduled appointment.

        Allowed status transitions:

        - PENDING -> CONFIRMED, REJECTED, CANCELLED
        - CONFIRMED -> IN_PROGRESS, CANCELLED, NO_SHOW
        - IN_PROGRESS -> COMPLETED

        Terminal statuses:

        - COMPLETED
        - CANCELLED
        - REJECTED
        - NO_SHOW

        Blocking statuses:

        - PENDING
        - CONFIRMED
        - IN_PROGRESS

        Blocking statuses are used to identify
        appointments that occupy scheduling time.

        Status transitions are subject to additional
        authorization and business rules enforced
        by the service layer.
        """,
    enumAsRef = true
)
public enum AppointmentStatus {

    // ==========================================
    // APPOINTMENT STATUSES
    // ==========================================

    PENDING,
    CONFIRMED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
    REJECTED,
    NO_SHOW;

    // ==========================================
    // ALLOWED STATUS TRANSITIONS
    // ==========================================

    public Set<AppointmentStatus> allowedTransitions() {

        return switch (this) {

            case PENDING -> EnumSet.of(
                CONFIRMED,
                REJECTED,
                CANCELLED);

            case CONFIRMED -> EnumSet.of(
                IN_PROGRESS,
                CANCELLED,
                NO_SHOW);

            case IN_PROGRESS -> EnumSet.of(
                COMPLETED);

            case COMPLETED, CANCELLED,
                 REJECTED, NO_SHOW ->
                    EnumSet.noneOf(
                        AppointmentStatus.class);
        };
    }

    // ==========================================
    // STATUS TRANSITION VALIDATION
    // ==========================================

    public boolean canTransitionTo(
            AppointmentStatus targetStatus) {

        return allowedTransitions()
            .contains(targetStatus);
    }

    // ==========================================
    // BLOCKING APPOINTMENT STATUSES
    // ==========================================

    public static Set<AppointmentStatus>
            blockingStatuses() {

        return EnumSet.of(
            PENDING,
            CONFIRMED,
            IN_PROGRESS);
    }
}