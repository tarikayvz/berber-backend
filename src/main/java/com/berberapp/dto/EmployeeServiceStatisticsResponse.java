package com.berberapp.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeServiceStatisticsResponse",
    description = """
        Response payload containing service assignment
        statistics for the authenticated employee.

        Includes the total number of assigned services,
        the number of active services and the number
        of inactive services.

        Used within the employee dashboard response.
        """
)
public class EmployeeServiceStatisticsResponse {

    // ==========================================
    // SERVICE STATISTICS
    // ==========================================

    @Schema(
        description = """
            Total number of services assigned
            to the employee.
            """,
        example = "8",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long totalServices;

    @Schema(
        description = """
            Number of assigned services
            that are currently active.
            """,
        example = "6",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long activeServices;

    @Schema(
        description = """
            Number of assigned services
            that are currently inactive.
            """,
        example = "2",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long inactiveServices;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeServiceStatisticsResponse(

            long totalServices,

            long activeServices,

            long inactiveServices) {

        this.totalServices = totalServices;

        this.activeServices = activeServices;

        this.inactiveServices = inactiveServices;
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public long getTotalServices() {
        return totalServices;
    }

    public long getActiveServices() {
        return activeServices;
    }

    public long getInactiveServices() {
        return inactiveServices;
    }
}