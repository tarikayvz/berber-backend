package com.berberapp.dto;

import java.math.BigDecimal;

import com.berberapp.projection.EmployeeAppointmentStatisticsProjection;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeAppointmentStatisticsResponse",
    description = """
        Response payload containing employee appointment
        statistics and revenue information for the
        requested reporting period.

        Includes appointment counts grouped by status,
        expected revenue and completed revenue.

        Null aggregate values are converted to zero.
        """
)
public class EmployeeAppointmentStatisticsResponse {

    // ==========================================
    // APPOINTMENT STATISTICS
    // ==========================================

    @Schema(
        description = """
            Total number of appointments included
            in the employee statistics.
            """,
        example = "20",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long totalAppointments;

    @Schema(
        description = """
            Number of appointments currently
            in pending status.
            """,
        example = "2",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long pendingAppointments;

    @Schema(
        description = """
            Number of appointments currently
            in confirmed status.
            """,
        example = "5",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long confirmedAppointments;

    @Schema(
        description = """
            Number of appointments currently
            in progress.
            """,
        example = "1",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long inProgressAppointments;

    @Schema(
        description = """
            Number of appointments that have
            been completed.
            """,
        example = "9",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long completedAppointments;

    @Schema(
        description = """
            Number of appointments that have
            been cancelled.
            """,
        example = "1",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long cancelledAppointments;

    @Schema(
        description = """
            Number of appointments that have
            been rejected.
            """,
        example = "1",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long rejectedAppointments;

    @Schema(
        description = """
            Number of appointments marked
            as no-show.
            """,
        example = "1",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long noShowAppointments;

    // ==========================================
    // REVENUE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Expected appointment revenue calculated
            for the employee within the reporting period.
            Returns zero when the aggregate value is null.
            """,
        example = "5950.00",
        type = "number",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final BigDecimal expectedRevenue;

    @Schema(
        description = """
            Revenue associated with completed appointments
            for the employee within the reporting period.
            Returns zero when the aggregate value is null.
            """,
        example = "3150.00",
        type = "number",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final BigDecimal completedRevenue;

    // ==========================================
    // PROJECTION CONSTRUCTOR
    // ==========================================

    public EmployeeAppointmentStatisticsResponse(
            EmployeeAppointmentStatisticsProjection projection) {

        this.totalAppointments =
                safeLong(projection.getTotalAppointments());

        this.pendingAppointments =
                safeLong(projection.getPendingAppointments());

        this.confirmedAppointments =
                safeLong(projection.getConfirmedAppointments());

        this.inProgressAppointments =
                safeLong(projection.getInProgressAppointments());

        this.completedAppointments =
                safeLong(projection.getCompletedAppointments());

        this.cancelledAppointments =
                safeLong(projection.getCancelledAppointments());

        this.rejectedAppointments =
                safeLong(projection.getRejectedAppointments());

        this.noShowAppointments =
                safeLong(projection.getNoShowAppointments());

        this.expectedRevenue =
                safeMoney(projection.getExpectedRevenue());

        this.completedRevenue =
                safeMoney(projection.getCompletedRevenue());
    }

    // ==========================================
    // DEFAULT CONSTRUCTOR
    // ==========================================

    public EmployeeAppointmentStatisticsResponse() {

        this.totalAppointments = 0L;
        this.pendingAppointments = 0L;
        this.confirmedAppointments = 0L;
        this.inProgressAppointments = 0L;
        this.completedAppointments = 0L;
        this.cancelledAppointments = 0L;
        this.rejectedAppointments = 0L;
        this.noShowAppointments = 0L;

        this.expectedRevenue = BigDecimal.ZERO;
        this.completedRevenue = BigDecimal.ZERO;
    }

    // ==========================================
    // NULL-SAFE HELPER METHODS
    // ==========================================

    private static long safeLong(Long value) {

        return value == null ? 0L : value;
    }

    private static BigDecimal safeMoney(BigDecimal value) {

        return value == null ? BigDecimal.ZERO : value;
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public long getTotalAppointments() {
        return totalAppointments;
    }

    public long getPendingAppointments() {
        return pendingAppointments;
    }

    public long getConfirmedAppointments() {
        return confirmedAppointments;
    }

    public long getInProgressAppointments() {
        return inProgressAppointments;
    }

    public long getCompletedAppointments() {
        return completedAppointments;
    }

    public long getCancelledAppointments() {
        return cancelledAppointments;
    }

    public long getRejectedAppointments() {
        return rejectedAppointments;
    }

    public long getNoShowAppointments() {
        return noShowAppointments;
    }

    public BigDecimal getExpectedRevenue() {
        return expectedRevenue;
    }

    public BigDecimal getCompletedRevenue() {
        return completedRevenue;
    }
}