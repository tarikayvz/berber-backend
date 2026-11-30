package com.berberapp.controller;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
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

import com.berberapp.dto.AppointmentReasonRequest;
import com.berberapp.dto.AppointmentResponse;
import com.berberapp.dto.AppointmentSummaryResponse;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.service.AppointmentStatusService;
import com.berberapp.service.OwnerAppointmentService;

@RestController
@RequestMapping("/api/owner/appointments")
@Tag(
    name = "Owner Appointment Management",
    description = """
        Appointment management operations
        for authenticated barber business owners.

        Allows owners to retrieve and filter appointments,
        view appointment details and daily summaries,
        confirm, reject, cancel, start and complete
        appointments, and mark appointments as no-show.

        All endpoints require the BARBER_OWNER role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class OwnerAppointmentController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final AppointmentStatusService
        appointmentStatusService;

    private final OwnerAppointmentService
        ownerAppointmentService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public OwnerAppointmentController(
            AppointmentStatusService appointmentStatusService,
            OwnerAppointmentService ownerAppointmentService) {

        this.appointmentStatusService =
            appointmentStatusService;

        this.ownerAppointmentService =
            ownerAppointmentService;
    }

    // ==========================================
    // RANDEVULARI LISTELE VE FILTRELE
    // GET /api/owner/appointments/shop/{shopId}
    // ==========================================

    @Operation(
        summary = "Get and filter shop appointments",
        description = """
            Returns appointments associated with
            the specified barber shop.

            Shop ID must be provided
            as a path parameter.

            Start date and end date are required
            query parameters.

            Employee ID and appointment status
            can be provided as optional filters.

            Dates must use the ISO date format
            (yyyy-MM-dd).

            Owner identity is obtained from
            the authenticated security context.

            Shop ownership, date range validation
            and appointment filtering rules are
            handled by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Shop appointments retrieved successfully"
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
    @GetMapping("/shop/{shopId}")
    public ResponseEntity<List<AppointmentResponse>>
            getAppointments(

                @Parameter(
                    description = "Unique ID of the barber shop",
                    required = true,
                    example = "1"
                )
                @PathVariable Long shopId,

                @Parameter(
                    description = "Start date of the appointment search in yyyy-MM-dd format",
                    required = true,
                    example = "2026-12-01"
                )
                @RequestParam
                @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE)
                LocalDate startDate,

                @Parameter(
                    description = "End date of the appointment search in yyyy-MM-dd format",
                    required = true,
                    example = "2026-12-07"
                )
                @RequestParam
                @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE)
                LocalDate endDate,

                @Parameter(
                    description = "Optional employee ID filter",
                    required = false,
                    example = "2"
                )
                @RequestParam(required = false)
                Long employeeId,

                @Parameter(
                    description = "Optional appointment status filter",
                    required = false
                )
                @RequestParam(required = false)
                AppointmentStatus status,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            ownerAppointmentService.getAppointments(
                shopId,
                startDate,
                endDate,
                employeeId,
                status,
                authentication.getName()));
    }

    // ==========================================
    // RANDEVU DETAYINI GETIR
    // GET /api/owner/appointments/{appointmentId}
    // ==========================================

    @Operation(
        summary = "Get appointment details by ID",
        description = """
            Returns detailed information about
            the specified appointment.

            Appointment ID must be provided
            as a path parameter.

            Owner identity is obtained from
            the authenticated security context.

            Appointment ownership and access checks
            are handled by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Appointment details retrieved successfully"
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
            getAppointmentById(

                @Parameter(
                    description = "Unique ID of the appointment",
                    required = true,
                    example = "1"
                )
                @PathVariable Long appointmentId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            ownerAppointmentService.getAppointmentById(
                appointmentId,
                authentication.getName()));
    }

    // ==========================================
    // GUNLUK RANDEVU OZETI
    // GET /api/owner/appointments/shop/{shopId}/summary
    // ==========================================

    @Operation(
        summary = "Get daily shop appointment summary",
        description = """
            Returns the daily appointment summary
            for the specified barber shop and date.

            Shop ID must be provided
            as a path parameter.

            Date must be provided as a query parameter
            in yyyy-MM-dd format.

            Owner identity is obtained from
            the authenticated security context.

            Shop ownership and appointment summary
            calculations are handled by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Daily appointment summary retrieved successfully"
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
    @GetMapping("/shop/{shopId}/summary")
    public ResponseEntity<AppointmentSummaryResponse>
            getDailySummary(

                @Parameter(
                    description = "Unique ID of the barber shop",
                    required = true,
                    example = "1"
                )
                @PathVariable Long shopId,

                @Parameter(
                    description = "Summary date in yyyy-MM-dd format",
                    required = true,
                    example = "2026-12-01"
                )
                @RequestParam
                @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE)
                LocalDate date,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            ownerAppointmentService.getDailySummary(
                shopId,
                date,
                authentication.getName()));
    }

    // ==========================================
    // RANDEVUYU ONAYLA
    // PATCH /api/owner/appointments/{appointmentId}/confirm
    // ==========================================

    @Operation(
        summary = "Confirm an appointment",
        description = """
            Confirms the specified appointment
            on behalf of the authenticated
            barber business owner.

            Appointment ID must be provided
            as a path parameter.

            Owner identity is obtained from
            the authenticated security context.

            Appointment ownership, confirmation
            eligibility and status transition rules
            are handled by the service layer.

            Returns the updated appointment information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Appointment confirmed successfully"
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
    @PatchMapping("/{appointmentId}/confirm")
    public ResponseEntity<AppointmentResponse>
            confirmAppointment(

                @Parameter(
                    description = "Unique ID of the appointment",
                    required = true,
                    example = "1"
                )
                @PathVariable Long appointmentId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            appointmentStatusService.confirmAppointment(
                appointmentId,
                authentication.getName()));
    }

    // ==========================================
    // RANDEVUYU REDDET
    // PATCH /api/owner/appointments/{appointmentId}/reject
    // ==========================================

    @Operation(
        summary = "Reject an appointment",
        description = """
            Rejects the specified appointment
            on behalf of the authenticated
            barber business owner.

            Appointment ID must be provided
            as a path parameter.

            Rejection reason information must
            be provided in the request body.

            Owner identity is obtained from
            the authenticated security context.

            Appointment ownership, reason validation
            and status transition rules are handled
            by the service layer.

            Returns the updated appointment information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Appointment rejected successfully"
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
    @PatchMapping("/{appointmentId}/reject")
    public ResponseEntity<AppointmentResponse>
            rejectAppointment(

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
            appointmentStatusService.rejectAppointment(
                appointmentId,
                request.getReason(),
                authentication.getName()));
    }

    // ==========================================
    // RANDEVUYU IPTAL ET
    // PATCH /api/owner/appointments/{appointmentId}/cancel
    // ==========================================

    @Operation(
        summary = "Cancel an appointment as owner",
        description = """
            Cancels the specified appointment
            on behalf of the authenticated
            barber business owner.

            Appointment ID must be provided
            as a path parameter.

            Cancellation reason information must
            be provided in the request body.

            Owner identity is obtained from
            the authenticated security context.

            Appointment ownership, cancellation
            eligibility and status transition rules
            are handled by the service layer.

            Returns the updated appointment information.

            Required role: BARBER_OWNER.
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
        ),

        @ApiResponse(
            responseCode = "415",
            ref = OpenApiConfig.UNSUPPORTED_MEDIA_TYPE_REF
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
            appointmentStatusService.cancelByOwner(
                appointmentId,
                request.getReason(),
                authentication.getName()));
    }

    // ==========================================
    // RANDEVUYU BASLAT
    // PATCH /api/owner/appointments/{appointmentId}/start
    // ==========================================

    @Operation(
        summary = "Start an appointment",
        description = """
            Starts the specified appointment
            on behalf of the authenticated
            barber business owner.

            Appointment ID must be provided
            as a path parameter.

            Owner identity is obtained from
            the authenticated security context.

            Appointment ownership, start eligibility
            and status transition rules are handled
            by the service layer.

            Returns the updated appointment information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Appointment started successfully"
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
    @PatchMapping("/{appointmentId}/start")
    public ResponseEntity<AppointmentResponse>
            startAppointment(

                @Parameter(
                    description = "Unique ID of the appointment",
                    required = true,
                    example = "1"
                )
                @PathVariable Long appointmentId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            appointmentStatusService.startAppointment(
                appointmentId,
                authentication.getName()));
    }

    // ==========================================
    // RANDEVUYU TAMAMLA
    // PATCH /api/owner/appointments/{appointmentId}/complete
    // ==========================================

    @Operation(
        summary = "Complete an appointment",
        description = """
            Completes the specified appointment
            on behalf of the authenticated
            barber business owner.

            Appointment ID must be provided
            as a path parameter.

            Owner identity is obtained from
            the authenticated security context.

            Appointment ownership, completion
            eligibility and status transition rules
            are handled by the service layer.

            Returns the updated appointment information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Appointment completed successfully"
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
    @PatchMapping("/{appointmentId}/complete")
    public ResponseEntity<AppointmentResponse>
            completeAppointment(

                @Parameter(
                    description = "Unique ID of the appointment",
                    required = true,
                    example = "1"
                )
                @PathVariable Long appointmentId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            appointmentStatusService.completeAppointment(
                appointmentId,
                authentication.getName()));
    }

    // ==========================================
    // MUSTERI GELMEDI
    // PATCH /api/owner/appointments/{appointmentId}/no-show
    // ==========================================

    @Operation(
        summary = "Mark an appointment as no-show",
        description = """
            Marks the specified appointment as no-show
            when the customer does not attend.

            Appointment ID must be provided
            as a path parameter.

            Owner identity is obtained from
            the authenticated security context.

            Appointment ownership, no-show eligibility,
            timing and status transition rules are
            handled by the service layer.

            Returns the updated appointment information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Appointment marked as no-show successfully"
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
    @PatchMapping("/{appointmentId}/no-show")
    public ResponseEntity<AppointmentResponse>
            markNoShow(

                @Parameter(
                    description = "Unique ID of the appointment",
                    required = true,
                    example = "1"
                )
                @PathVariable Long appointmentId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            appointmentStatusService.markNoShow(
                appointmentId,
                authentication.getName()));
    }
}