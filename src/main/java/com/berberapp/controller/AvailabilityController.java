package com.berberapp.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.berberapp.config.OpenApiConfig;

import com.berberapp.dto.AvailabilityResponse;
import com.berberapp.service.AvailabilityService;

@RestController
@RequestMapping("/api/customer")
@Tag(
    name = "Appointment Availability",
    description = """
        Appointment availability operations for customers.

        Allows customers to query available appointment
        time slots for a selected employee, service and date.

        All endpoints require the CUSTOMER role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class AvailabilityController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final AvailabilityService
        availabilityService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AvailabilityController(
            AvailabilityService availabilityService) {

        this.availabilityService =
            availabilityService;
    }

    // ==========================================
    // MUSАIT RANDEVU SAATLERINI GETIR
    // ==========================================

    @Operation(
        summary = "Get available appointment slots",
        description = """
            Returns available appointment time slots
            for the selected employee, service and date.

            The employee ID, service ID and appointment
            date must be provided as query parameters.

            The date must use the ISO format YYYY-MM-DD.

            Availability calculations and business rules
            are handled by the service layer.

            Required role: CUSTOMER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Available time slots retrieved successfully"
        ),

        @ApiResponse(
            responseCode = "400",
            ref = OpenApiConfig.BAD_REQUEST_REF
        ),

        @ApiResponse(
            responseCode = "401",
            ref = OpenApiConfig.UNAUTHORIZED_REF
        ),

        @ApiResponse(
            responseCode = "403",
            ref = OpenApiConfig.FORBIDDEN_REF
        ),

        @ApiResponse(
            responseCode = "500",
            ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF
        ),

        @ApiResponse(
            responseCode = "404",
            ref = OpenApiConfig.NOT_FOUND_REF
        )
    })
    @GetMapping("/availability")
    public ResponseEntity<AvailabilityResponse>
            getAvailableSlots(

                @Parameter(
                    description = "Unique ID of the selected employee",
                    required = true,
                    example = "1"
                )
                @RequestParam Long employeeId,

                @Parameter(
                    description = "Unique ID of the selected service",
                    required = true,
                    example = "2"
                )
                @RequestParam Long serviceId,

                @Parameter(
                    description = "Appointment date in YYYY-MM-DD format",
                    required = true,
                    example = "2026-12-01"
                )
                @RequestParam
                @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE)
                LocalDate date) {

        AvailabilityResponse response =
            availabilityService.getAvailableSlots(
                employeeId,
                serviceId,
                date);

        return ResponseEntity.ok(response);
    }
}