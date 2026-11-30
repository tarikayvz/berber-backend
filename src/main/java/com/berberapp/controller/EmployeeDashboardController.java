package com.berberapp.controller;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.berberapp.config.OpenApiConfig;

import com.berberapp.dto.EmployeeDashboardResponse;
import com.berberapp.dto.EmployeeAppointmentStatisticsResponse;
import com.berberapp.dto.EmployeePeriodPerformanceResponse;

import com.berberapp.exception.UnauthorizedException;

import com.berberapp.security.AuthenticatedUserPrincipal;

import com.berberapp.service.EmployeeDashboardService;

@RestController
@RequestMapping("/api/employee/dashboard")
@Tag(
    name = "Employee Dashboard",
    description = """
        Dashboard and performance reporting operations
        for authenticated employees.

        Allows employees to retrieve their dashboard,
        daily appointment statistics, weekly performance
        and monthly performance information.

        All endpoints require the EMPLOYEE role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class EmployeeDashboardController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final EmployeeDashboardService
        employeeDashboardService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeDashboardController(
            EmployeeDashboardService employeeDashboardService) {

        this.employeeDashboardService =
            employeeDashboardService;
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
                "Kullanici kimligi gecersiz"
            );
        }

        return principal;
    }

    // ==========================================
    // GET MAIN DASHBOARD
    // ==========================================

    @Operation(
        summary = "Get my employee dashboard",
        description = """
            Returns the main dashboard information
            for the authenticated employee.

            Employee identity is obtained from
            the authenticated security context.

            Dashboard data retrieval and calculations
            are handled by the service layer.

            No additional request parameters are required.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee dashboard retrieved successfully"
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
    public EmployeeDashboardResponse getDashboard(

            @Parameter(hidden = true)
            Authentication authentication) {

        return employeeDashboardService.getDashboard(

            getPrincipal(authentication)

        );
    }

    // ==========================================
    // GET DAILY STATISTICS
    // ==========================================

    @Operation(
        summary = "Get daily appointment statistics",
        description = """
            Returns daily appointment statistics
            for the authenticated employee.

            Employee identity is obtained from
            the authenticated security context.

            Date calculations and appointment
            statistics are handled by the service layer.

            No additional request parameters are required.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Daily appointment statistics retrieved successfully"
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
    @GetMapping("/daily")
    public EmployeeAppointmentStatisticsResponse
            getDailyStatistics(

                @Parameter(hidden = true)
                Authentication authentication) {

        return employeeDashboardService.getDailyStatistics(

            getPrincipal(authentication)

        );
    }

    // ==========================================
    // GET WEEKLY PERFORMANCE
    // ==========================================

    @Operation(
        summary = "Get weekly employee performance",
        description = """
            Returns weekly performance information
            for the authenticated employee.

            Employee identity is obtained from
            the authenticated security context.

            Weekly reporting period and performance
            calculations are handled by the service layer.

            No additional request parameters are required.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Weekly employee performance retrieved successfully"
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
    @GetMapping("/weekly")
    public EmployeePeriodPerformanceResponse
            getWeeklyPerformance(

                @Parameter(hidden = true)
                Authentication authentication) {

        return employeeDashboardService.getWeeklyPerformance(

            getPrincipal(authentication)

        );
    }

    // ==========================================
    // GET MONTHLY PERFORMANCE
    // ==========================================

    @Operation(
        summary = "Get monthly employee performance",
        description = """
            Returns monthly performance information
            for the authenticated employee.

            Employee identity is obtained from
            the authenticated security context.

            Monthly reporting period and performance
            calculations are handled by the service layer.

            No additional request parameters are required.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Monthly employee performance retrieved successfully"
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
    @GetMapping("/monthly")
    public EmployeePeriodPerformanceResponse
            getMonthlyPerformance(

                @Parameter(hidden = true)
                Authentication authentication) {

        return employeeDashboardService.getMonthlyPerformance(

            getPrincipal(authentication)

        );
    }
}