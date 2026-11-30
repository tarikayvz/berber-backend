package com.berberapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeLeaveRequestRejectRequest",
    description = """
        Request payload for rejecting an employee
        leave request. Contains the rejection reason
        provided by the business owner.
        """
)
public class EmployeeLeaveRequestRejectRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Reason for rejecting the employee leave request.
            Must not be null, empty or contain only whitespace.
            Maximum length is 1000 characters.
            """,
        example = "Belirtilen tarihte personel ihtiyaci bulunmaktadir.",
        minLength = 1,
        maxLength = 1000,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Ret nedeni zorunludur")
    @Size(
        max = 1000,
        message = "Ret nedeni en fazla 1000 karakter olabilir"
    )
    private String rejectionReason;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeLeaveRequestRejectRequest() {

    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(
            String rejectionReason) {

        this.rejectionReason = rejectionReason;
    }
}