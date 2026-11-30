package com.berberapp.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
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

import com.berberapp.dto.EmployeeAppointmentResponse;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.exception.UnauthorizedException;

import com.berberapp.security.AuthenticatedUserPrincipal;

import com.berberapp.service.EmployeeAppointmentService;
import com.berberapp.service.AppointmentStatusService;

@RestController
@RequestMapping("/api/employee/appointments")
@Tag(
    name = "Employee Appointments",
    description = """
        Appointment management operations for employees.

        Allows authenticated employees to view
        their appointments, filter appointment lists,
        start and complete appointments, and mark
        appointments as no-show.

        All endpoints require the EMPLOYEE role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class EmployeeAppointmentController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final EmployeeAppointmentService
        employeeAppointmentService;

    private final AppointmentStatusService
        appointmentStatusService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeAppointmentController(

            EmployeeAppointmentService
                employeeAppointmentService,

            AppointmentStatusService
                appointmentStatusService) {

        this.employeeAppointmentService =
            employeeAppointmentService;

        this.appointmentStatusService =
            appointmentStatusService;
    }

    // ==========================================
    // AUTHENTICATED PRINCIPAL GETIR
    // ==========================================

    private AuthenticatedUserPrincipal getPrincipal(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal()
                    instanceof AuthenticatedUserPrincipal principal)) {

            throw new UnauthorizedException(
                "INVALID_AUTHENTICATED_USER",
                "Kullanici kimligi gecersiz");
        }

        return principal;
    }

    // ==========================================
    // CALISANIN RANDEVULARINI GETIR
    // ==========================================

    @Operation(
        summary = "Get my employee appointments",
        description = """
            Returns appointments belonging to
            the authenticated employee within
            the specified date range.

            Start date and end date are required.

            Appointment status is an optional filter.

            Dates must use the ISO format YYYY-MM-DD.

            Employee identity is obtained from
            the authenticated security context.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Appointments retrieved successfully"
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
        )
    })
    @GetMapping
    public ResponseEntity<List<EmployeeAppointmentResponse>>
            getMyAppointments(

            @Parameter(
                description = "Start date in YYYY-MM-DD format",
                required = true,
                example = "2026-12-01"
            )
            @RequestParam("startDate")
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @Parameter(
                description = "End date in YYYY-MM-DD format",
                required = true,
                example = "2026-12-07"
            )
            @RequestParam("endDate")
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @Parameter(
                description = "Optional appointment status filter",
                required = false
            )
            @RequestParam(
                value = "status",
                required = false)
            AppointmentStatus status,

            @Parameter(hidden = true)
            Authentication authentication) {

        List<EmployeeAppointmentResponse> response =
            employeeAppointmentService
                .getMyAppointments(

                    startDate,

                    endDate,

                    status,

                    authentication.getName()
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // RANDEVU DETAYINI GETIR
    // ==========================================

    @Operation(
        summary = "Get my appointment by ID",
        description = """
            Returns detailed information about
            the specified employee appointment.

            Employee identity is obtained from
            the authenticated security context.

            Appointment access and ownership checks
            are handled by the service layer.

            Required role: EMPLOYEE.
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
    public ResponseEntity<EmployeeAppointmentResponse>
            getMyAppointmentById(

            @Parameter(
                description = "Unique ID of the appointment",
                required = true,
                example = "1"
            )
            @PathVariable("appointmentId")
            Long appointmentId,

            @Parameter(hidden = true)
            Authentication authentication) {

        EmployeeAppointmentResponse response =
            employeeAppointmentService
                .getMyAppointmentById(

                    appointmentId,

                    authentication.getName()
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // BUGUNKU RANDEVULARI GETIR
    // ==========================================

    @Operation(
        summary = "Get today's appointments",
        description = """
            Returns today's appointments belonging
            to the authenticated employee.

            Employee identity is obtained from
            the authenticated security context.

            Date calculations and appointment filtering
            are handled by the service layer.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Today's appointments retrieved successfully"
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
    @GetMapping("/today")
    public ResponseEntity<List<EmployeeAppointmentResponse>>
            getTodayAppointments(

            @Parameter(hidden = true)
            Authentication authentication) {

        List<EmployeeAppointmentResponse> response =
            employeeAppointmentService
                .getTodayAppointments(
                    authentication.getName());

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // YAKLASAN RANDEVULARI GETIR
    // ==========================================

    @Operation(
        summary = "Get upcoming appointments",
        description = """
            Returns upcoming appointments belonging
            to the authenticated employee.

            An optional limit parameter can be used
            to control the number of returned appointments.

            Default limit and validation rules
            are handled by the service layer.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Upcoming appointments retrieved successfully"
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
        )
    })
    @GetMapping("/upcoming")
    public ResponseEntity<List<EmployeeAppointmentResponse>>
            getUpcomingAppointments(

            @Parameter(
                description = "Optional maximum number of appointments to return",
                required = false,
                example = "5"
            )
            @RequestParam(
                value = "limit",
                required = false)
            Integer limit,

            @Parameter(hidden = true)
            Authentication authentication) {

        List<EmployeeAppointmentResponse> response =
            employeeAppointmentService
                .getUpcomingAppointments(

                    limit,

                    authentication.getName()
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // CALISAN RANDEVUYU BASLATIR
    // ==========================================

    @Operation(
        summary = "Start an appointment",
        description = """
            Starts the appointment identified
            by the provided appointment ID.

            The authenticated employee principal
            is obtained from the security context.

            Appointment ownership and status transition
            rules are handled by the service layer.

            Returns the updated appointment information.

            Required role: EMPLOYEE.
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
    public ResponseEntity<EmployeeAppointmentResponse>
            startAppointment(

            @Parameter(
                description = "Unique ID of the appointment",
                required = true,
                example = "1"
            )
            @PathVariable("appointmentId")
            Long appointmentId,

            @Parameter(hidden = true)
            Authentication authentication) {

        AuthenticatedUserPrincipal principal =
            getPrincipal(authentication);

        EmployeeAppointmentResponse response =
            appointmentStatusService
                .startByEmployee(

                    appointmentId,

                    principal
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // CALISAN RANDEVUYU TAMAMLAR
    // ==========================================

    @Operation(
        summary = "Complete an appointment",
        description = """
            Completes the appointment identified
            by the provided appointment ID.

            The authenticated employee principal
            is obtained from the security context.

            Appointment ownership and completion
            rules are handled by the service layer.

            Returns the updated appointment information.

            Required role: EMPLOYEE.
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
    public ResponseEntity<EmployeeAppointmentResponse>
            completeAppointment(

            @Parameter(
                description = "Unique ID of the appointment",
                required = true,
                example = "1"
            )
            @PathVariable("appointmentId")
            Long appointmentId,

            @Parameter(hidden = true)
            Authentication authentication) {

        AuthenticatedUserPrincipal principal =
            getPrincipal(authentication);

        EmployeeAppointmentResponse response =
            appointmentStatusService
                .completeByEmployee(

                    appointmentId,

                    principal
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // CALISAN NO_SHOW ISARETLER
    // ==========================================

    @Operation(
        summary = "Mark an appointment as no-show",
        description = """
            Marks the specified appointment as no-show
            when the customer does not attend.

            The authenticated employee principal
            is obtained from the security context.

            Appointment ownership, timing and status
            transition rules are handled by
            the service layer.

            Returns the updated appointment information.

            Required role: EMPLOYEE.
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
    public ResponseEntity<EmployeeAppointmentResponse>
            markNoShow(

            @Parameter(
                description = "Unique ID of the appointment",
                required = true,
                example = "1"
            )
            @PathVariable("appointmentId")
            Long appointmentId,

            @Parameter(hidden = true)
            Authentication authentication) {

        AuthenticatedUserPrincipal principal =
            getPrincipal(authentication);

        EmployeeAppointmentResponse response =
            appointmentStatusService
                .markNoShowByEmployee(

                    appointmentId,

                    principal
                );

        return ResponseEntity.ok(response);
    }
}