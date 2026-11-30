package com.berberapp.dto;

import java.time.LocalDate;

import com.berberapp.projection.EmployeeDailyStatisticsProjection;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeDailyPerformanceResponse",
    description = """
        Response payload containing daily appointment
        statistics and revenue information for an employee.

        Extends EmployeeAppointmentStatisticsResponse
        with the date associated with the daily
        performance statistics.

        Supports both projection-based statistics
        and zero-valued statistics for a specified date.
        """,
    allOf = {
        EmployeeAppointmentStatisticsResponse.class
    }
)
public class EmployeeDailyPerformanceResponse
        extends EmployeeAppointmentStatisticsResponse {

    // ==========================================
    // DAILY PERFORMANCE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Date associated with the employee's
            daily performance statistics.
            Uses ISO-8601 date format.
            """,
        type = "string",
        format = "date",
        example = "2026-12-01",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDate date;

    // ==========================================
    // PROJECTION CONSTRUCTOR
    // ==========================================

    public EmployeeDailyPerformanceResponse(
            EmployeeDailyStatisticsProjection projection) {

        super(projection);

        this.date = projection.getDate();
    }

    // ==========================================
    // ZERO STATISTICS CONSTRUCTOR
    // ==========================================

    public EmployeeDailyPerformanceResponse(
            LocalDate date) {

        super();

        this.date = date;
    }

    // ==========================================
    // GETTER
    // ==========================================

    public LocalDate getDate() {
        return date;
    }
}