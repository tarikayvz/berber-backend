package com.berberapp.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "NotificationType",
    description = """
        Represents the event type associated
        with a notification.

        APPOINTMENT NOTIFICATIONS:

        - APPOINTMENT_CREATED:
          A new appointment has been created.

        - APPOINTMENT_CONFIRMED:
          An appointment has been confirmed.

        - APPOINTMENT_REJECTED:
          An appointment has been rejected.

        - APPOINTMENT_CANCELLED_BY_CUSTOMER:
          An appointment has been cancelled
          by the customer.

        - APPOINTMENT_CANCELLED_BY_OWNER:
          An appointment has been cancelled
          by the barber shop owner.

        - APPOINTMENT_AUTO_CANCELLED:
          An appointment has been cancelled
          automatically by the system.

        - APPOINTMENT_STARTED:
          An appointment has started.

        - APPOINTMENT_COMPLETED:
          An appointment has been completed.

        - APPOINTMENT_NO_SHOW:
          An appointment has been marked
          as a no-show.

        - APPOINTMENT_REMINDER:
          Reminder for an upcoming appointment.

        BARBER APPLICATION NOTIFICATIONS:

        - BARBER_APPLICATION_CREATED:
          A new barber shop application
          has been created.

        - BARBER_APPLICATION_APPROVED:
          A barber shop application
          has been approved.

        - BARBER_APPLICATION_REJECTED:
          A barber shop application
          has been rejected.

        EMPLOYEE NOTIFICATIONS:

        - EMPLOYEE_WORKING_HOURS_UPDATED:
          Employee working hours have been updated.

        - EMPLOYEE_LEAVE_CREATED:
          A new employee leave record
          has been created.

        - EMPLOYEE_LEAVE_UPDATED:
          An employee leave record
          has been updated.

        - EMPLOYEE_LEAVE_DELETED:
          An employee leave record
          has been deleted.

        - EMPLOYEE_SERVICE_ASSIGNED:
          A service has been assigned
          to an employee.

        - EMPLOYEE_SERVICE_REMOVED:
          A service assignment has been removed
          from an employee.

        - EMPLOYEE_PROFILE_UPDATED:
          An employee profile has been updated.

        LEAVE REQUEST NOTIFICATIONS:

        - LEAVE_REQUEST_CREATED:
          A new employee leave request
          has been created.

        - LEAVE_REQUEST_UPDATED:
          An employee leave request
          has been updated.

        - LEAVE_REQUEST_CANCELLED:
          An employee leave request
          has been cancelled.

        - LEAVE_REQUEST_APPROVED:
          An employee leave request
          has been approved.

        - LEAVE_REQUEST_REJECTED:
          An employee leave request
          has been rejected.

        SYSTEM NOTIFICATIONS:

        - SYSTEM_ANNOUNCEMENT:
          A general system announcement.

        Notification types identify the event
        associated with a notification.

        Related resources are identified separately
        through referenceType and referenceId.

        Notification creation, recipient selection
        and delivery rules are managed by the
        application service layer.
        """,
    enumAsRef = true
)
public enum NotificationType {

    // ==========================================
    // APPOINTMENT NOTIFICATIONS
    // ==========================================

    APPOINTMENT_CREATED,

    APPOINTMENT_CONFIRMED,

    APPOINTMENT_REJECTED,

    APPOINTMENT_CANCELLED_BY_CUSTOMER,

    APPOINTMENT_CANCELLED_BY_OWNER,

    APPOINTMENT_AUTO_CANCELLED,

    APPOINTMENT_STARTED,

    APPOINTMENT_COMPLETED,

    APPOINTMENT_NO_SHOW,

    APPOINTMENT_REMINDER,

    // ==========================================
    // BARBER APPLICATION NOTIFICATIONS
    // ==========================================

    BARBER_APPLICATION_CREATED,

    BARBER_APPLICATION_APPROVED,

    BARBER_APPLICATION_REJECTED,

    // ==========================================
    // EMPLOYEE NOTIFICATIONS
    // ==========================================

    EMPLOYEE_WORKING_HOURS_UPDATED,

    EMPLOYEE_LEAVE_CREATED,

    EMPLOYEE_LEAVE_UPDATED,

    EMPLOYEE_LEAVE_DELETED,

    EMPLOYEE_SERVICE_ASSIGNED,

    EMPLOYEE_SERVICE_REMOVED,

    EMPLOYEE_PROFILE_UPDATED,

    // ==========================================
    // LEAVE REQUEST NOTIFICATIONS
    // ==========================================

    LEAVE_REQUEST_CREATED,

    LEAVE_REQUEST_UPDATED,

    LEAVE_REQUEST_CANCELLED,

    LEAVE_REQUEST_APPROVED,

    LEAVE_REQUEST_REJECTED,

    // ==========================================
    // SYSTEM NOTIFICATIONS
    // ==========================================

    SYSTEM_ANNOUNCEMENT
}