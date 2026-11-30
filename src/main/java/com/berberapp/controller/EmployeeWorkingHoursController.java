package com.berberapp.controller;

import java.time.DayOfWeek;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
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

import com.berberapp.dto.EmployeeWorkingHoursRequest;
import com.berberapp.dto.EmployeeWorkingHoursResponse;

import com.berberapp.service.EmployeeWorkingHoursService;

@RestController
@RequestMapping(
    "/api/owner/employees/{employeeId}/working-hours")
@Tag(
    name = "Owner Employee Working Hours",
    description = """
        Employee working hours management operations
        for authenticated barber business owners.

        Allows owners to configure daily working hours,
        save weekly schedules and retrieve employee
        working hours information.

        All endpoints require the BARBER_OWNER role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class EmployeeWorkingHoursController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final EmployeeWorkingHoursService
        workingHoursService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeWorkingHoursController(
            EmployeeWorkingHoursService workingHoursService) {

        this.workingHoursService =
            workingHoursService;
    }

    // ==========================================
    // TEK GUN KAYDET
    // PUT /api/owner/employees/{employeeId}/working-hours
    // ==========================================

    @Operation(
        summary = "Save employee daily working hours",
        description = """
            Saves working hours for a specific day
            of the week for the selected employee.

            Employee ID must be provided
            as a path parameter.

            Daily working hours details must
            be provided in the request body.

            Owner identity is obtained from
            the authenticated security context.

            Employee ownership and working hours
            validation rules are handled
            by the service layer.

            Returns the saved working hours information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee daily working hours saved successfully"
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
    @PutMapping
    public ResponseEntity<EmployeeWorkingHoursResponse>
            saveWorkingHours(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable Long employeeId,

                @Valid @RequestBody
                EmployeeWorkingHoursRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            workingHoursService.saveWorkingHours(
                employeeId,
                request,
                authentication.getName()));
    }

    // ==========================================
    // HAFTALIK PROGRAM KAYDET
    // PUT /api/owner/employees/{employeeId}/working-hours/weekly
    // ==========================================

    @Operation(
        summary = "Save employee weekly working schedule",
        description = """
            Saves the weekly working schedule
            for the specified employee.

            Employee ID must be provided
            as a path parameter.

            The request body must contain a list
            of daily working hours configurations.

            Each working hours request is subject
            to validation.

            Owner identity is obtained from
            the authenticated security context.

            Employee ownership, weekly schedule
            validation and persistence rules are
            handled by the service layer.

            Returns the saved working hours information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee weekly working schedule saved successfully"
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
    @PutMapping("/weekly")
    public ResponseEntity<List<EmployeeWorkingHoursResponse>>
            saveWeeklySchedule(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable Long employeeId,

                @Valid @RequestBody
                List<@Valid EmployeeWorkingHoursRequest> requests,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            workingHoursService.saveWeeklySchedule(
                employeeId,
                requests,
                authentication.getName()));
    }

    // ==========================================
    // TUM CALISMA SAATLERINI GETIR
    // GET /api/owner/employees/{employeeId}/working-hours
    // ==========================================

    @Operation(
        summary = "Get employee working hours",
        description = """
            Returns the working hours configured
            for the specified employee.

            Employee ID must be provided
            as a path parameter.

            Owner identity is obtained from
            the authenticated security context.

            Employee ownership and working hours
            retrieval are handled by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee working hours retrieved successfully"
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
    @GetMapping
    public ResponseEntity<List<EmployeeWorkingHoursResponse>>
            getWorkingHours(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable Long employeeId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            workingHoursService.getWorkingHours(
                employeeId,
                authentication.getName()));
    }

    // ==========================================
    // BELIRLI BIR GUNU GETIR
    // GET /api/owner/employees/{employeeId}/working-hours/{day}
    // ==========================================

    @Operation(
        summary = "Get employee working hours by day",
        description = """
            Returns the working hours configured
            for the specified employee and day
            of the week.

            Employee ID and day must be provided
            as path parameters.

            The day parameter must be a valid
            DayOfWeek enum value.

            Owner identity is obtained from
            the authenticated security context.

            Employee ownership and working hours
            retrieval are handled by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee working hours for the specified day retrieved successfully"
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
    @GetMapping("/{day}")
    public ResponseEntity<EmployeeWorkingHoursResponse>
            getWorkingHoursByDay(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable Long employeeId,

                @Parameter(
                    description = "Day of the week",
                    required = true,
                    example = "MONDAY"
                )
                @PathVariable DayOfWeek day,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            workingHoursService.getWorkingHoursByDay(
                employeeId,
                day,
                authentication.getName()));
    }
}