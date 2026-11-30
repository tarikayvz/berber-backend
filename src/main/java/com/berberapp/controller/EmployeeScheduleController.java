package com.berberapp.controller;

import java.time.DayOfWeek;
import java.util.List;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.berberapp.config.OpenApiConfig;

import com.berberapp.dto.EmployeeOwnWorkingHoursResponse;
import com.berberapp.dto.EmployeeOwnServiceResponse;
import com.berberapp.dto.EmployeeOwnLeaveResponse;

import com.berberapp.exception.UnauthorizedException;

import com.berberapp.security.AuthenticatedUserPrincipal;

import com.berberapp.service.EmployeeScheduleService;

@RestController
@RequestMapping("/api/employee")
@Tag(
    name = "Employee Schedule Management",
    description = """
        Schedule information operations
        for authenticated employees.

        Allows employees to retrieve their own
        working hours, assigned services and
        leave records.

        All operations are read-only.

        All endpoints require the EMPLOYEE role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class EmployeeScheduleController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final EmployeeScheduleService
        employeeScheduleService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeScheduleController(
            EmployeeScheduleService employeeScheduleService) {

        this.employeeScheduleService =
            employeeScheduleService;
    }

    // ==========================================
    // AUTHENTICATED PRINCIPAL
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
    // GET ALL OWN WORKING HOURS
    // GET /api/employee/working-hours
    // ==========================================

    @Operation(
        summary = "Get my working hours",
        description = """
            Returns the working hours configured
            for the authenticated employee.

            Employee identity is obtained from
            the authenticated security context.

            No additional request parameters are required.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Working hours retrieved successfully"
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
    @GetMapping("/working-hours")
    public List<EmployeeOwnWorkingHoursResponse>
            getMyWorkingHours(

                @Parameter(hidden = true)
                Authentication authentication) {

        return employeeScheduleService
            .getMyWorkingHours(
                getPrincipal(authentication));
    }

    // ==========================================
    // GET TODAY WORKING HOURS
    // GET /api/employee/working-hours/today
    // ==========================================

    @Operation(
        summary = "Get my working hours for today",
        description = """
            Returns today's working hours
            for the authenticated employee.

            Current date determination and
            working hours retrieval are handled
            by the service layer.

            No additional request parameters are required.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Today's working hours retrieved successfully"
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
    @GetMapping("/working-hours/today")
    public EmployeeOwnWorkingHoursResponse
            getTodayWorkingHours(

                @Parameter(hidden = true)
                Authentication authentication) {

        return employeeScheduleService
            .getTodayWorkingHours(
                getPrincipal(authentication));
    }

    // ==========================================
    // GET WORKING HOURS BY DAY
    // GET /api/employee/working-hours/{day}
    // ==========================================

    @Operation(
        summary = "Get my working hours by day",
        description = """
            Returns the working hours configured
            for the specified day of the week.

            The day parameter must be a valid
            DayOfWeek enum value.

            Employee identity is obtained from
            the authenticated security context.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Working hours retrieved successfully"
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
    @GetMapping("/working-hours/{day}")
    public EmployeeOwnWorkingHoursResponse
            getMyWorkingHoursByDay(

                @Parameter(
                    description = "Day of the week",
                    required = true,
                    example = "MONDAY"
                )
                @PathVariable("day")
                DayOfWeek day,

                @Parameter(hidden = true)
                Authentication authentication) {

        return employeeScheduleService
            .getMyWorkingHoursByDay(
                day,
                getPrincipal(authentication));
    }

    // ==========================================
    // GET ALL OWN SERVICES
    // GET /api/employee/services
    // ==========================================

    @Operation(
        summary = "Get my assigned services",
        description = """
            Returns the services assigned
            to the authenticated employee.

            Employee identity is obtained from
            the authenticated security context.

            Service assignment retrieval is
            handled by the service layer.

            No additional request parameters are required.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Assigned services retrieved successfully"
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
    @GetMapping("/services")
    public List<EmployeeOwnServiceResponse>
            getMyServices(

                @Parameter(hidden = true)
                Authentication authentication) {

        return employeeScheduleService
            .getMyServices(
                getPrincipal(authentication));
    }

    // ==========================================
    // GET OWN SERVICE DETAIL
    // GET /api/employee/services/{serviceId}
    // ==========================================

    @Operation(
        summary = "Get my assigned service by ID",
        description = """
            Returns detailed information about
            the specified assigned service.

            Employee identity is obtained from
            the authenticated security context.

            Service assignment and access checks
            are handled by the service layer.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Assigned service retrieved successfully"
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
    @GetMapping("/services/{serviceId}")
    public EmployeeOwnServiceResponse
            getMyServiceById(

                @Parameter(
                    description = "Unique ID of the assigned service",
                    required = true,
                    example = "1"
                )
                @PathVariable("serviceId")
                Long serviceId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return employeeScheduleService
            .getMyServiceById(
                serviceId,
                getPrincipal(authentication));
    }

    // ==========================================
    // GET ALL OWN LEAVES
    // GET /api/employee/leaves
    // ==========================================

    @Operation(
        summary = "Get my leave records",
        description = """
            Returns leave records associated
            with the authenticated employee.

            Employee identity is obtained from
            the authenticated security context.

            Leave record retrieval is handled
            by the service layer.

            No additional request parameters are required.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee leave records retrieved successfully"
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
    @GetMapping("/leaves")
    public List<EmployeeOwnLeaveResponse>
            getMyLeaves(

                @Parameter(hidden = true)
                Authentication authentication) {

        return employeeScheduleService
            .getMyLeaves(
                getPrincipal(authentication));
    }

    // ==========================================
    // GET UPCOMING LEAVES
    // GET /api/employee/leaves/upcoming
    // ==========================================

    @Operation(
        summary = "Get my upcoming leaves",
        description = """
            Returns upcoming leave records
            for the authenticated employee.

            Employee identity is obtained from
            the authenticated security context.

            Date calculations and upcoming leave
            filtering are handled by the service layer.

            No additional request parameters are required.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Upcoming leave records retrieved successfully"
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
    @GetMapping("/leaves/upcoming")
    public List<EmployeeOwnLeaveResponse>
            getUpcomingLeaves(

                @Parameter(hidden = true)
                Authentication authentication) {

        return employeeScheduleService
            .getUpcomingLeaves(
                getPrincipal(authentication));
    }

    // ==========================================
    // GET CURRENT LEAVES
    // GET /api/employee/leaves/current
    // ==========================================

    @Operation(
        summary = "Get my current leaves",
        description = """
            Returns current leave records
            for the authenticated employee.

            Employee identity is obtained from
            the authenticated security context.

            Current leave determination and
            date filtering are handled by
            the service layer.

            No additional request parameters are required.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Current leave records retrieved successfully"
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
    @GetMapping("/leaves/current")
    public List<EmployeeOwnLeaveResponse>
            getCurrentLeaves(

                @Parameter(hidden = true)
                Authentication authentication) {

        return employeeScheduleService
            .getCurrentLeaves(
                getPrincipal(authentication));
    }

    // ==========================================
    // GET OWN LEAVE DETAIL
    // GET /api/employee/leaves/{leaveId}
    // ==========================================

    @Operation(
        summary = "Get my leave record by ID",
        description = """
            Returns detailed information about
            the specified employee leave record.

            Employee identity is obtained from
            the authenticated security context.

            Leave ownership and access checks
            are handled by the service layer.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee leave record retrieved successfully"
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
    @GetMapping("/leaves/{leaveId}")
    public EmployeeOwnLeaveResponse
            getMyLeaveById(

                @Parameter(
                    description = "Unique ID of the employee leave record",
                    required = true,
                    example = "1"
                )
                @PathVariable("leaveId")
                Long leaveId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return employeeScheduleService
            .getMyLeaveById(
                leaveId,
                getPrincipal(authentication));
    }
}