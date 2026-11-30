package com.berberapp.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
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

import com.berberapp.dto.BarberApplicationResponse;
import com.berberapp.dto.RejectApplicationRequest;

import com.berberapp.entity.BarberApplication;

import com.berberapp.service.BarberApplicationService;

@RestController
@RequestMapping("/api/admin")
@Tag(
    name = "Admin Management",
    description = """
        Administrative operations for managing
        barber applications.

        All endpoints require the ADMIN role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class AdminController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final BarberApplicationService
        applicationService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AdminController(
            BarberApplicationService applicationService) {

        this.applicationService = applicationService;
    }

    // ==========================================
    // TUM BASVURULARI GETIR
    // ==========================================

    @Operation(
        summary = "Get all barber applications",
        description = """
            Returns all barber applications
            regardless of their current status.

            Required role: ADMIN.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Applications retrieved successfully"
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
    @GetMapping("/applications")
    public ResponseEntity<List<BarberApplicationResponse>>
            getAllApplications() {

        List<BarberApplicationResponse> responses =
            applicationService.getAllApplications()
                .stream()
                .map(BarberApplicationResponse::new)
                .toList();

        return ResponseEntity.ok(responses);
    }

    // ==========================================
    // BEKLEYEN BASVURULARI GETIR
    // ==========================================

    @Operation(
        summary = "Get pending barber applications",
        description = """
            Returns barber applications that are
            waiting for administrative review.

            Required role: ADMIN.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Pending applications retrieved successfully"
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
    @GetMapping("/applications/pending")
    public ResponseEntity<List<BarberApplicationResponse>>
            getPendingApplications() {

        List<BarberApplicationResponse> responses =
            applicationService.getPendingApplications()
                .stream()
                .map(BarberApplicationResponse::new)
                .toList();

        return ResponseEntity.ok(responses);
    }

    // ==========================================
    // BASVURUYU ONAYLA
    // ==========================================

    @Operation(
        summary = "Approve a barber application",
        description = """
            Approves the barber application
            identified by the provided ID.

            Returns the updated application information.

            Required role: ADMIN.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Application approved successfully"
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
    @PatchMapping("/applications/{id}/approve")
    public ResponseEntity<BarberApplicationResponse>
            approveApplication(

                @Parameter(
                    description = "Unique ID of the barber application",
                    required = true,
                    example = "1"
                )
                @PathVariable Long id) {

        BarberApplication application =
            applicationService.approveApplication(id);

        return ResponseEntity.ok(
            new BarberApplicationResponse(application));
    }

    // ==========================================
    // BASVURUYU REDDET
    // ==========================================

    @Operation(
        summary = "Reject a barber application",
        description = """
            Rejects the barber application
            identified by the provided ID.

            The rejection reason is provided
            in the request body.

            Returns the updated application information.

            Required role: ADMIN.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Application rejected successfully"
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
    @PatchMapping("/applications/{id}/reject")
    public ResponseEntity<BarberApplicationResponse>
            rejectApplication(

                @Parameter(
                    description = "Unique ID of the barber application",
                    required = true,
                    example = "1"
                )
                @PathVariable Long id,

                @Valid @RequestBody
                RejectApplicationRequest request) {

        BarberApplication application =
            applicationService.rejectApplication(
                id,
                request.getReason());

        return ResponseEntity.ok(
            new BarberApplicationResponse(application));
    }
}