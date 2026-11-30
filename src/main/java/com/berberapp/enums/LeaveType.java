package com.berberapp.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "LeaveType",
    description = """
        Represents the type of employee leave
        or employee leave request.

        Available leave types:

        - ANNUAL_LEAVE: Leave requested or recorded
          as annual vacation leave.

        - SICK_LEAVE: Leave related to illness
          or health conditions.

        - PERSONAL_LEAVE: Leave requested or recorded
          for personal reasons.

        - HOURLY_LEAVE: Leave covering a specific
          period of time within a day.

        Used in employee leave management and
        employee leave request operations.

        Leave periods and eligibility are subject
        to validation and business rules enforced
        by the service layer.
        """,
    enumAsRef = true
)
public enum LeaveType {

    ANNUAL_LEAVE,

    SICK_LEAVE,

    PERSONAL_LEAVE,

    HOURLY_LEAVE
}