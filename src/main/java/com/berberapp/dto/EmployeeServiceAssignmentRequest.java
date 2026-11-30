package com.berberapp.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeServiceAssignmentRequest",
    description = """
        Request payload for assigning an existing
        barber service to an employee.
        Contains the identifier of the service
        to be assigned.
        """
)
public class EmployeeServiceAssignmentRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the barber service
            to be assigned to the employee.
            Must be a positive integer.
            """,
        example = "2",
        minimum = "1",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Hizmet ID zorunludur")
    @Positive(message = "Hizmet ID pozitif olmalidir")
    private Long serviceId;

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public Long getServiceId() {
        return serviceId;
    }

    public void setServiceId(Long serviceId) {
        this.serviceId = serviceId;
    }
}