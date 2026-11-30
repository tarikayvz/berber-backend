package com.berberapp.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeWorkStatus",
    description = """
        Represents the current work status
        of an employee.

        Available statuses:

        - WORKING: Employee is currently within
          the scheduled working period.

        - ON_LEAVE: Employee is currently on leave.

        - DAY_OFF: Employee has a scheduled
          non-working day.

        - BEFORE_SHIFT: The scheduled working
          period has not started yet.

        - AFTER_SHIFT: The scheduled working
          period has already ended.

        - NOT_CONFIGURED: Working hours have not
          been configured for the relevant day.

        The work status is used in the employee
        dashboard to provide information about
        the employee's current working condition.

        This status does not necessarily indicate
        availability for a new appointment.
        """,
    enumAsRef = true
)
public enum EmployeeWorkStatus {

    WORKING,

    ON_LEAVE,

    DAY_OFF,

    BEFORE_SHIFT,

    AFTER_SHIFT,

    NOT_CONFIGURED
}