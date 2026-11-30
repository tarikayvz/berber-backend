package com.berberapp.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.berberapp.config.OpenApiConfig;

import com.berberapp.dto.AppointmentRequest;
import com.berberapp.dto.AppointmentResponse;
import com.berberapp.dto.AppointmentReasonRequest;

import com.berberapp.service.AppointmentService;
import com.berberapp.service.AppointmentStatusService;

@RestController
@RequestMapping("/api/customer/appointments")
@Tag(
    name = "Customer Appointments",
    description = """
        Customer appointment management operations.

        Allows authenticated customers to create,
        list, view and cancel their own appointments.

        All endpoints require the CUSTOMER role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class AppointmentController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final AppointmentService appointmentService;

    private final AppointmentStatusService
        appointmentStatusService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AppointmentController(
            AppointmentService appointmentService,
            AppointmentStatusService appointmentStatusService) {

        this.appointmentService =
            appointmentService;

        this.appointmentStatusService =
            appointmentStatusService;
    }

    // ==========================================
    // RANDEVU OLUSTUR
    // ==========================================

    @Operation(
        summary = "Create a new appointment",
        description = """
            Creates a new appointment for the
            authenticated customer.

            Appointment details are provided
            in the request body.

            Appointment validation and availability
            checks are handled by the service layer.

            Required role: CUSTOMER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "201",
            description = "Appointment created successfully"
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
        ),

        @ApiResponse(
            responseCode = "409",
            ref = OpenApiConfig.CONFLICT_REF
        ),

        @ApiResponse(
            responseCode = "415",
            ref = OpenApiConfig.UNSUPPORTED_MEDIA_TYPE_REF
        )
    })
    @PostMapping
    public ResponseEntity<AppointmentResponse>
            createAppointment(

                @Valid @RequestBody
                    AppointmentRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        AppointmentResponse response =
            appointmentService.createAppointment(
                request,
                authentication.getName());

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
    }

    // ==========================================
    // RANDEVULARIMI LISTELE
    // ==========================================

    @Operation(
        summary = "Get my appointments",
        description = """
            Returns the appointments belonging
            to the authenticated customer.

            Customer identity is obtained from
            the authenticated security context.

            Required role: CUSTOMER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Appointments retrieved successfully"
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
        )
    })
    @GetMapping
    public ResponseEntity<List<AppointmentResponse>>
            getMyAppointments(

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            appointmentService.getMyAppointments(
                authentication.getName()));
    }

    // ==========================================
    // RANDEVU DETAYI
    // ==========================================

    @Operation(
        summary = "Get my appointment by ID",
        description = """
            Returns detailed information about
            the specified appointment.

            Customers can only access their
            own appointments.

            Required role: CUSTOMER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Appointment retrieved successfully"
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
    @GetMapping("/{appointmentId}")
    public ResponseEntity<AppointmentResponse>
            getMyAppointmentById(

                @Parameter(
                    description = "Unique ID of the appointment",
                    required = true,
                    example = "1"
                )
                @PathVariable Long appointmentId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            appointmentService.getMyAppointmentById(
                appointmentId,
                authentication.getName()));
    }

    // ==========================================
    // MUSTERI RANDEVUYU IPTAL EDER
    // ==========================================

    @Operation(
        summary = "Cancel my appointment",
        description = """
            Cancels an appointment belonging
            to the authenticated customer.

            The cancellation reason is provided
            in the request body.

            Appointment ownership and cancellation
            rules are handled by the service layer.

            Returns the updated appointment information.

            Required role: CUSTOMER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Appointment cancelled successfully"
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
        ),

        @ApiResponse(
            responseCode = "409",
            ref = OpenApiConfig.CONFLICT_REF
        )
    })
    @PatchMapping("/{appointmentId}/cancel")
    public ResponseEntity<AppointmentResponse>
            cancelAppointment(

                @Parameter(
                    description = "Unique ID of the appointment",
                    required = true,
                    example = "1"
                )
                @PathVariable Long appointmentId,

                @Valid @RequestBody
                    AppointmentReasonRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            appointmentStatusService.cancelByCustomer(
                appointmentId,
                request.getReason(),
                authentication.getName()));
    }
}