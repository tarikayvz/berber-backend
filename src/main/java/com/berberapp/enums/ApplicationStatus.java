package com.berberapp.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "ApplicationStatus",
    description = """
        Represents the current status of a
        barber shop application.

        Available statuses:

        - PENDING: Application is awaiting
          administrative review.

        - APPROVED: Application has been
          approved by an administrator.

        - REJECTED: Application has been
          rejected by an administrator.
        """,
    enumAsRef = true
)
public enum ApplicationStatus {

    PENDING,

    APPROVED,

    REJECTED
}