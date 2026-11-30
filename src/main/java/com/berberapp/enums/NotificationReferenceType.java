package com.berberapp.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "NotificationReferenceType",
    description = """
        Represents the type of resource associated
        with a notification.

        Available reference types:

        - APPOINTMENT: References an appointment.

        - BARBER_APPLICATION: References a barber
          shop application.

        - BARBER_SHOP: References a barber shop.

        - EMPLOYEE: References an employee record.

        - EMPLOYEE_LEAVE: References an employee
          leave record.

        - USER: References a user account.

        - EMPLOYEE_WORKING_HOURS: References an
          employee working hours record.

        - BARBER_SERVICE: References a service
          provided by a barber shop.

        - EMPLOYEE_LEAVE_REQUEST: References an
          employee leave request.

        Used together with the referenceId field
        to identify the resource associated
        with a notification.

        Client applications may use this information
        to determine the appropriate resource
        or navigation destination.

        Access to referenced resources remains
        subject to authorization and business rules
        enforced by the service layer.
        """,
    enumAsRef = true
)
public enum NotificationReferenceType {

    APPOINTMENT,

    BARBER_APPLICATION,

    BARBER_SHOP,

    EMPLOYEE,

    EMPLOYEE_LEAVE,

    USER,

    EMPLOYEE_WORKING_HOURS,

    BARBER_SERVICE,

    EMPLOYEE_LEAVE_REQUEST
}