package com.berberapp.controller;

import java.util.List;

import jakarta.validation.Valid;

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

import com.berberapp.dto.EmployeeLeaveRequestRejectRequest;
import com.berberapp.dto.EmployeeLeaveRequestResponse;
import com.berberapp.dto.LeaveRequestStatisticsResponse;

import com.berberapp.enums.LeaveRequestStatus;

import com.berberapp.exception.UnauthorizedException;

import com.berberapp.service.OwnerLeaveRequestService;

@RestController
@RequestMapping("/api/owner/leave-requests")
@Tag(
    name = "Owner Leave Request Management",
    description = """
        Employee leave request management operations
        for authenticated barber business owners.

        Allows owners to retrieve and filter employee
        leave requests, review pending requests,
        approve or reject requests and retrieve
        leave request statistics.

        All endpoints require the BARBER_OWNER role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class OwnerLeaveRequestController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final OwnerLeaveRequestService
        leaveRequestService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public OwnerLeaveRequestController(
            OwnerLeaveRequestService leaveRequestService) {

        this.leaveRequestService =
            leaveRequestService;
    }

    // ==========================================
    // GET AUTHENTICATED EMAIL
    // ==========================================

    private String getEmail(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().isBlank()) {

            throw new UnauthorizedException(
                "INVALID_AUTHENTICATED_USER",
                "Gecersiz kullanici oturumu");
        }

        return authentication.getName();
    }

    // ==========================================
    // GET LEAVE REQUESTS
    // GET /api/owner/leave-requests
    // ==========================================

    @Operation(
        summary = "Get and filter employee leave requests",
        description = """
            Returns employee leave requests accessible
            to the authenticated barber business owner.

            Shop ID, employee ID and leave request
            status can be provided as optional filters.

            Owner identity is obtained from
            the authenticated security context.

            Ownership, access validation and
            leave request filtering rules are
            handled by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee leave requests retrieved successfully"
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
    public ResponseEntity<List<EmployeeLeaveRequestResponse>>
            getLeaveRequests(

                @Parameter(
                    description = "Optional barber shop ID filter",
                    required = false,
                    example = "1"
                )
                @RequestParam(
                    name = "shopId",
                    required = false)
                Long shopId,

                @Parameter(
                    description = "Optional employee ID filter",
                    required = false,
                    example = "2"
                )
                @RequestParam(
                    name = "employeeId",
                    required = false)
                Long employeeId,

                @Parameter(
                    description = "Optional leave request status filter",
                    required = false
                )
                @RequestParam(
                    name = "status",
                    required = false)
                LeaveRequestStatus status,

                @Parameter(hidden = true)
                Authentication authentication) {

        String email = getEmail(authentication);

        List<EmployeeLeaveRequestResponse> response =
            leaveRequestService.getLeaveRequests(
                shopId,
                employeeId,
                status,
                email);

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET PENDING LEAVE REQUESTS
    // GET /api/owner/leave-requests/pending
    // ==========================================

    @Operation(
        summary = "Get pending employee leave requests",
        description = """
            Returns pending employee leave requests
            accessible to the authenticated
            barber business owner.

            Shop ID and employee ID can be
            provided as optional filters.

            Owner identity is obtained from
            the authenticated security context.

            Ownership and pending leave request
            filtering rules are handled
            by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Pending leave requests retrieved successfully"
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
    @GetMapping("/pending")
    public ResponseEntity<List<EmployeeLeaveRequestResponse>>
            getPendingLeaveRequests(

                @Parameter(
                    description = "Optional barber shop ID filter",
                    required = false,
                    example = "1"
                )
                @RequestParam(
                    name = "shopId",
                    required = false)
                Long shopId,

                @Parameter(
                    description = "Optional employee ID filter",
                    required = false,
                    example = "2"
                )
                @RequestParam(
                    name = "employeeId",
                    required = false)
                Long employeeId,

                @Parameter(hidden = true)
                Authentication authentication) {

        String email = getEmail(authentication);

        List<EmployeeLeaveRequestResponse> response =
            leaveRequestService.getPendingLeaveRequests(
                shopId,
                employeeId,
                email);

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET LEAVE REQUEST BY ID
    // GET /api/owner/leave-requests/{id}
    // ==========================================

    @Operation(
        summary = "Get employee leave request by ID",
        description = """
            Returns detailed information about
            the specified employee leave request.

            Leave request ID must be provided
            as a path parameter.

            Owner identity is obtained from
            the authenticated security context.

            Leave request ownership and access
            checks are handled by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee leave request retrieved successfully"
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
    @GetMapping("/{id}")
    public ResponseEntity<EmployeeLeaveRequestResponse>
            getLeaveRequestById(

                @Parameter(
                    description = "Unique ID of the employee leave request",
                    required = true,
                    example = "1"
                )
                @PathVariable("id")
                Long requestId,

                @Parameter(hidden = true)
                Authentication authentication) {

        String email = getEmail(authentication);

        EmployeeLeaveRequestResponse response =
            leaveRequestService.getLeaveRequestById(
                requestId,
                email);

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // APPROVE LEAVE REQUEST
    // PATCH /api/owner/leave-requests/{id}/approve
    // ==========================================

    @Operation(
        summary = "Approve an employee leave request",
        description = """
            Approves the specified employee leave
            request on behalf of the authenticated
            barber business owner.

            Leave request ID must be provided
            as a path parameter.

            Owner identity is obtained from
            the authenticated security context.

            Ownership, approval eligibility,
            leave validation and status transition
            rules are handled by the service layer.

            Returns the updated leave request information.

            No request body is required.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee leave request approved successfully"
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
    @PatchMapping("/{id}/approve")
    public ResponseEntity<EmployeeLeaveRequestResponse>
            approveLeaveRequest(

                @Parameter(
                    description = "Unique ID of the employee leave request",
                    required = true,
                    example = "1"
                )
                @PathVariable("id")
                Long requestId,

                @Parameter(hidden = true)
                Authentication authentication) {

        String email = getEmail(authentication);

        EmployeeLeaveRequestResponse response =
            leaveRequestService.approveLeaveRequest(
                requestId,
                email);

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // REJECT LEAVE REQUEST
    // PATCH /api/owner/leave-requests/{id}/reject
    // ==========================================

    @Operation(
        summary = "Reject an employee leave request",
        description = """
            Rejects the specified employee leave
            request on behalf of the authenticated
            barber business owner.

            Leave request ID must be provided
            as a path parameter.

            Rejection information must be provided
            in the request body.

            Owner identity is obtained from
            the authenticated security context.

            Ownership, rejection eligibility,
            request validation and status transition
            rules are handled by the service layer.

            Returns the updated leave request information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee leave request rejected successfully"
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
    @PatchMapping("/{id}/reject")
    public ResponseEntity<EmployeeLeaveRequestResponse>
            rejectLeaveRequest(

                @Parameter(
                    description = "Unique ID of the employee leave request",
                    required = true,
                    example = "1"
                )
                @PathVariable("id")
                Long requestId,

                @Valid @RequestBody
                EmployeeLeaveRequestRejectRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        String email = getEmail(authentication);

        EmployeeLeaveRequestResponse response =
            leaveRequestService.rejectLeaveRequest(
                requestId,
                request,
                email);

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET LEAVE REQUEST STATISTICS
    // GET /api/owner/leave-requests/statistics
    // ==========================================

    @Operation(
        summary = "Get employee leave request statistics",
        description = """
            Returns employee leave request statistics
            for the authenticated barber business owner.

            Shop ID can be provided as
            an optional query parameter.

            Owner identity is obtained from
            the authenticated security context.

            Ownership, filtering and statistics
            calculations are handled by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Leave request statistics retrieved successfully"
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
    @GetMapping("/statistics")
    public ResponseEntity<LeaveRequestStatisticsResponse>
            getLeaveRequestStatistics(

                @Parameter(
                    description = "Optional barber shop ID filter",
                    required = false,
                    example = "1"
                )
                @RequestParam(
                    name = "shopId",
                    required = false)
                Long shopId,

                @Parameter(hidden = true)
                Authentication authentication) {

        String email = getEmail(authentication);

        LeaveRequestStatisticsResponse response =
            leaveRequestService.getLeaveRequestStatistics(
                shopId,
                email);

        return ResponseEntity.ok(response);
    }
}