package com.berberapp.dto;

import java.util.List;

import com.berberapp.enums.LeaveRequestStatus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "LeaveRequestStatisticsResponse",
    description = """
        Response payload containing aggregated employee
        leave request statistics.

        Includes the total number of leave requests
        and individual counts for pending, approved,
        rejected and cancelled requests.

        Used in employee dashboards and barber shop
        leave request management operations.
        """
)
public class LeaveRequestStatisticsResponse {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Total number of leave requests.

            Calculated as the sum of pending,
            approved, rejected and cancelled
            leave request counts.
            """,
        example = "20",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long totalRequests;

    @Schema(
        description = """
            Number of leave requests currently
            awaiting review.

            Represents requests with PENDING status.
            """,
        example = "4",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long pendingRequests;

    @Schema(
        description = """
            Number of approved leave requests.

            Represents requests with APPROVED status.
            """,
        example = "12",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long approvedRequests;

    @Schema(
        description = """
            Number of rejected leave requests.

            Represents requests with REJECTED status.
            """,
        example = "3",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long rejectedRequests;

    @Schema(
        description = """
            Number of cancelled leave requests.

            Represents requests with CANCELLED status.
            """,
        example = "1",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long cancelledRequests;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public LeaveRequestStatisticsResponse(

            long pendingRequests,

            long approvedRequests,

            long rejectedRequests,

            long cancelledRequests) {

        if (pendingRequests < 0

                || approvedRequests < 0

                || rejectedRequests < 0

                || cancelledRequests < 0) {

            throw new IllegalArgumentException(

                    "Izin talebi sayilari negatif olamaz");
        }

        this.pendingRequests = pendingRequests;

        this.approvedRequests = approvedRequests;

        this.rejectedRequests = rejectedRequests;

        this.cancelledRequests = cancelledRequests;

        this.totalRequests =

                pendingRequests

                + approvedRequests

                + rejectedRequests

                + cancelledRequests;
    }

    // ==========================================
    // CREATE EMPTY STATISTICS
    // ==========================================

    public static LeaveRequestStatisticsResponse empty() {

        return new LeaveRequestStatisticsResponse(

                0L,

                0L,

                0L,

                0L);
    }

    // ==========================================
    // CREATE FROM GROUPED QUERY RESULTS
    // ==========================================

    public static LeaveRequestStatisticsResponse
            fromGroupedResults(List<Object[]> results) {

        if (results == null || results.isEmpty()) {

            return empty();
        }

        long pending = 0L;

        long approved = 0L;

        long rejected = 0L;

        long cancelled = 0L;

        for (Object[] row : results) {

            if (row == null

                    || row.length != 2

                    || !(row[0] instanceof LeaveRequestStatus)

                    || !(row[1] instanceof Number)) {

                throw new IllegalArgumentException(

                        "Gecersiz izin talebi istatistik sonucu");
            }

            LeaveRequestStatus status =

                    (LeaveRequestStatus) row[0];

            long count =

                    ((Number) row[1]).longValue();

            if (count < 0) {

                throw new IllegalArgumentException(

                        "Izin talebi sayisi negatif olamaz");
            }

            switch (status) {

                case PENDING ->

                    pending += count;

                case APPROVED ->

                    approved += count;

                case REJECTED ->

                    rejected += count;

                case CANCELLED ->

                    cancelled += count;
            }
        }

        return new LeaveRequestStatisticsResponse(

                pending,

                approved,

                rejected,

                cancelled);
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public long getTotalRequests() {
        return totalRequests;
    }

    public long getPendingRequests() {
        return pendingRequests;
    }

    public long getApprovedRequests() {
        return approvedRequests;
    }

    public long getRejectedRequests() {
        return rejectedRequests;
    }

    public long getCancelledRequests() {
        return cancelledRequests;
    }
}