package com.berberapp.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "AppointmentSummaryResponse",
    description = """
        Response payload containing daily appointment
        statistics and revenue information for a
        specific barber shop and date.
        Includes appointment counts grouped by status,
        expected revenue and completed revenue.
        """
)
public class AppointmentSummaryResponse {

    // ==========================================
    // SHOP AND DATE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the barber shop
            associated with the appointment summary.
            """,
        example = "3",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long shopId;

    @Schema(
        description = """
            Date for which the appointment summary
            is generated.
            Uses ISO-8601 date format.
            """,
        type = "string",
        format = "date",
        example = "2026-12-01",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private LocalDate date;

    // ==========================================
    // APPOINTMENT STATISTICS
    // ==========================================

    @Schema(
        description = """
            Total number of appointments included
            in the daily summary.
            """,
        example = "20",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private long totalAppointments;

    @Schema(
        description = """
            Number of appointments currently
            in pending status.
            """,
        example = "2",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private long pendingAppointments;

    @Schema(
        description = """
            Number of appointments currently
            in confirmed status.
            """,
        example = "5",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private long confirmedAppointments;

    @Schema(
        description = """
            Number of appointments currently
            in progress.
            """,
        example = "1",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private long inProgressAppointments;

    @Schema(
        description = """
            Number of appointments that have
            been completed.
            """,
        example = "9",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private long completedAppointments;

    @Schema(
        description = """
            Number of appointments that have
            been cancelled.
            """,
        example = "1",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private long cancelledAppointments;

    @Schema(
        description = """
            Number of appointments that have
            been rejected.
            """,
        example = "1",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private long rejectedAppointments;

    @Schema(
        description = """
            Number of appointments marked
            as no-show.
            """,
        example = "1",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private long noShowAppointments;

    // ==========================================
    // REVENUE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Expected appointment revenue calculated
            for the specified barber shop and date.
            """,
        example = "5950.00",
        type = "number",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private BigDecimal expectedRevenue;

    @Schema(
        description = """
            Revenue associated with completed appointments
            for the specified barber shop and date.
            """,
        example = "3150.00",
        type = "number",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private BigDecimal completedRevenue;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AppointmentSummaryResponse(
            Long shopId,
            LocalDate date,
            long totalAppointments,
            long pendingAppointments,
            long confirmedAppointments,
            long inProgressAppointments,
            long completedAppointments,
            long cancelledAppointments,
            long rejectedAppointments,
            long noShowAppointments,
            BigDecimal expectedRevenue,
            BigDecimal completedRevenue) {

        this.shopId = shopId;
        this.date = date;

        this.totalAppointments = totalAppointments;
        this.pendingAppointments = pendingAppointments;
        this.confirmedAppointments = confirmedAppointments;
        this.inProgressAppointments = inProgressAppointments;
        this.completedAppointments = completedAppointments;
        this.cancelledAppointments = cancelledAppointments;
        this.rejectedAppointments = rejectedAppointments;
        this.noShowAppointments = noShowAppointments;

        this.expectedRevenue = expectedRevenue;
        this.completedRevenue = completedRevenue;
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Long getShopId() {
        return shopId;
    }

    public LocalDate getDate() {
        return date;
    }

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