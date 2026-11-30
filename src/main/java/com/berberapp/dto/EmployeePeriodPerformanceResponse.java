package com.berberapp.dto;

import java.time.LocalDate;
import java.util.List;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeePeriodPerformanceResponse",
    description = """
        Response payload containing employee appointment
        and revenue performance information for a
        specified reporting period.

        Includes the reporting period start and end dates,
        aggregated appointment statistics and a daily
        performance breakdown.

        Used for weekly and monthly employee
        performance reports.
        """
)
public class EmployeePeriodPerformanceResponse {

    // ==========================================
    // REPORTING PERIOD
    // ==========================================

    @Schema(
        description = """
            Start date of the employee
            performance reporting period.

            Uses ISO-8601 date format.
            """,
        type = "string",
        format = "date",
        example = "2026-11-30",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDate startDate;

    @Schema(
        description = """
            End date of the employee
            performance reporting period.

            Uses ISO-8601 date format.
            """,
        type = "string",
        format = "date",
        example = "2026-12-06",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDate endDate;

    // ==========================================
    // AGGREGATED PERIOD STATISTICS
    // ==========================================

    @Schema(
        description = """
            Aggregated appointment counts and revenue
            statistics for the employee within
            the reporting period.
            """,
        implementation =
            EmployeeAppointmentStatisticsResponse.class,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final EmployeeAppointmentStatisticsResponse
            statistics;

    // ==========================================
    // DAILY PERFORMANCE BREAKDOWN
    // ==========================================

    @ArraySchema(
        arraySchema = @Schema(
            description = """
                Daily appointment and revenue performance
                records associated with the reporting period.

                Each record contains its corresponding date
                and appointment statistics.
                """,
            accessMode = Schema.AccessMode.READ_ONLY
        ),
        schema = @Schema(
            implementation =
                EmployeeDailyPerformanceResponse.class
        )
    )
    private final List<EmployeeDailyPerformanceResponse>
            dailyPerformance;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeePeriodPerformanceResponse(

            LocalDate startDate,

            LocalDate endDate,

            EmployeeAppointmentStatisticsResponse statistics,

            List<EmployeeDailyPerformanceResponse>
                    dailyPerformance) {

        this.startDate = startDate;

        this.endDate = endDate;

        this.statistics = statistics;

        this.dailyPerformance =
                List.copyOf(dailyPerformance);
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public EmployeeAppointmentStatisticsResponse
            getStatistics() {

        return statistics;
    }

    public List<EmployeeDailyPerformanceResponse>
            getDailyPerformance() {

        return dailyPerformance;
    }
}