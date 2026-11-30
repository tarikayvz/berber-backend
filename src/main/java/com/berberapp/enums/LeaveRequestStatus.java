package com.berberapp.enums;

import java.util.EnumSet;
import java.util.Set;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "LeaveRequestStatus",
    description = """
        Represents the current lifecycle status
        of an employee leave request.

        Available statuses:

        - PENDING: Leave request is awaiting
          review by the barber shop owner.

        - APPROVED: Leave request has been approved.

        - REJECTED: Leave request has been rejected.

        - CANCELLED: Leave request has been cancelled.

        Allowed status transitions:

        - PENDING -> APPROVED, REJECTED, CANCELLED

        Terminal statuses:

        - APPROVED
        - REJECTED
        - CANCELLED

        Only pending leave requests can transition
        to another status.

        Terminal statuses do not allow further
        status transitions.

        Status transitions are subject to additional
        authorization and business rules enforced
        by the service layer.
        """,
    enumAsRef = true
)
public enum LeaveRequestStatus {

    // ==========================================
    // LEAVE REQUEST STATUSES
    // ==========================================

    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED;

    // ==========================================
    // ALLOWED STATUS TRANSITIONS
    // ==========================================

    public Set<LeaveRequestStatus> allowedTransitions() {

        return switch (this) {

            case PENDING -> EnumSet.of(
                    APPROVED,
                    REJECTED,
                    CANCELLED);

            case APPROVED, REJECTED, CANCELLED ->
                    EnumSet.noneOf(
                            LeaveRequestStatus.class);
        };
    }

    // ==========================================
    // VALIDATE STATUS TRANSITION
    // ==========================================

    public boolean canTransitionTo(
            LeaveRequestStatus targetStatus) {

        if (targetStatus == null) {
            return false;
        }

        return allowedTransitions()
                .contains(targetStatus);
    }

    // ==========================================
    // PENDING STATUS CHECK
    // ==========================================

    public boolean isPending() {

        return this == PENDING;
    }

    // ==========================================
    // TERMINAL STATUS CHECK
    // ==========================================

    public boolean isTerminal() {

        return this == APPROVED
                || this == REJECTED
                || this == CANCELLED;
    }
}