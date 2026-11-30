package com.berberapp.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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

import com.berberapp.dto.BarberApplicationRequest;
import com.berberapp.dto.BarberApplicationResponse;

import com.berberapp.entity.BarberApplication;

import com.berberapp.service.BarberApplicationService;

@RestController
@RequestMapping("/api/customer/applications")
@Tag(
    name = "Barber Applications",
    description = """
        Barber business application operations.

        Allows authenticated customers to submit
        new business applications and view their
        own application history.

        All endpoints require the CUSTOMER role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class BarberApplicationController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final BarberApplicationService
        applicationService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public BarberApplicationController(
            BarberApplicationService applicationService) {

        this.applicationService = applicationService;
    }

    // ==========================================
    // YENI ISLETME BASVURUSU
    // ==========================================

    @Operation(
        summary = "Create a new barber application",
        description = """
            Submits a new barber business application
            for the authenticated customer.

            Business application details are provided
            in the request body.

            Applicant identity is obtained from
            the authenticated security context.

            Application validation and business rules
            are handled by the service layer.

            Returns the created application information.

            Required role: CUSTOMER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "201",
            description = "Application created successfully"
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
            responseCode = "409",
            ref = OpenApiConfig.CONFLICT_REF
        ),

        @ApiResponse(
            responseCode = "415",
            ref = OpenApiConfig.UNSUPPORTED_MEDIA_TYPE_REF
        )
    })
    @PostMapping
    public ResponseEntity<BarberApplicationResponse>
            createApplication(

                @Valid @RequestBody
                BarberApplicationRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        String email = authentication.getName();

        BarberApplication application =
            applicationService.createApplication(
                request,
                email);

        BarberApplicationResponse response =
            new BarberApplicationResponse(application);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
    }

    // ==========================================
    // KENDI BASVURULARIMI GETIR
    // ==========================================

    @Operation(
        summary = "Get my barber applications",
        description = """
            Returns barber business applications
            belonging to the authenticated customer.

            Applicant identity is obtained from
            the authenticated security context.

            Customers can view their own application
            information and current application statuses.

            Required role: CUSTOMER.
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
    @GetMapping
    public ResponseEntity<List<BarberApplicationResponse>>
            getMyApplications(

                @Parameter(hidden = true)
                Authentication authentication) {

        String email = authentication.getName();

        List<BarberApplicationResponse> responses =
            applicationService.getMyApplications(email)
                .stream()
                .map(BarberApplicationResponse::new)
                .toList();

        return ResponseEntity.ok(responses);
    }
}