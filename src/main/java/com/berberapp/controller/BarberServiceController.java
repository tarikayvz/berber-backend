package com.berberapp.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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

import com.berberapp.dto.BarberServiceRequest;
import com.berberapp.dto.BarberServiceResponse;

import com.berberapp.service.BarberServiceManagement;

@RestController
@RequestMapping("/api/owner")
@Tag(
    name = "Owner Service Management",
    description = """
        Service management operations for barber owners.

        Allows authenticated business owners to create,
        list, update, activate and deactivate services
        associated with their barber shops.

        All endpoints require the BARBER_OWNER role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class BarberServiceController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final BarberServiceManagement
        barberServiceManagement;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public BarberServiceController(
            BarberServiceManagement barberServiceManagement) {

        this.barberServiceManagement =
            barberServiceManagement;
    }

    // ==========================================
    // YENI HIZMET OLUSTUR
    // ==========================================

    @Operation(
        summary = "Create a new barber service",
        description = """
            Creates a new service for the specified
            barber shop.

            Service details must be provided
            in the request body.

            Owner identity is obtained from
            the authenticated security context.

            Business ownership and service validation
            are handled by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "201",
            description = "Service created successfully"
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
    @PostMapping("/shops/{shopId}/services")
    public ResponseEntity<BarberServiceResponse>
            createService(

                @Parameter(
                    description = "Unique ID of the barber shop",
                    required = true,
                    example = "1"
                )
                @PathVariable Long shopId,

                @Valid @RequestBody
                BarberServiceRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        BarberServiceResponse response =
            barberServiceManagement.createService(
                shopId,
                request,
                authentication.getName());

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
    }

    // ==========================================
    // HIZMETLERI LISTELE
    // ==========================================

    @Operation(
        summary = "Get barber shop services",
        description = """
            Returns the services associated
            with the specified barber shop.

            The authenticated business owner's
            identity is obtained from the security context.

            Business ownership checks are handled
            by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Services retrieved successfully"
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
    @GetMapping("/shops/{shopId}/services")
    public ResponseEntity<List<BarberServiceResponse>>
            getServices(

                @Parameter(
                    description = "Unique ID of the barber shop",
                    required = true,
                    example = "1"
                )
                @PathVariable Long shopId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            barberServiceManagement.getServices(
                shopId,
                authentication.getName()));
    }

    // ==========================================
    // HIZMETI GUNCELLE
    // ==========================================

    @Operation(
        summary = "Update a barber service",
        description = """
            Updates the barber service identified
            by the provided service ID.

            Updated service details must be
            provided in the request body.

            Service ownership and validation checks
            are handled by the service layer.

            Returns the updated service information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Service updated successfully"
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
    @PutMapping("/services/{serviceId}")
    public ResponseEntity<BarberServiceResponse>
            updateService(

                @Parameter(
                    description = "Unique ID of the barber service",
                    required = true,
                    example = "1"
                )
                @PathVariable Long serviceId,

                @Valid @RequestBody
                BarberServiceRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            barberServiceManagement.updateService(
                serviceId,
                request,
                authentication.getName()));
    }

    // ==========================================
    // HIZMETI PASIF HALE GETIR
    // ==========================================

    @Operation(
        summary = "Deactivate a barber service",
        description = """
            Deactivates the barber service identified
            by the provided service ID.

            This operation changes the service status
            instead of deleting the service.

            Service ownership and status transition
            rules are handled by the service layer.

            Returns the updated service information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Service deactivated successfully"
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
    @PatchMapping("/services/{serviceId}/deactivate")
    public ResponseEntity<BarberServiceResponse>
            deactivateService(

                @Parameter(
                    description = "Unique ID of the barber service",
                    required = true,
                    example = "1"
                )
                @PathVariable Long serviceId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            barberServiceManagement.deactivateService(
                serviceId,
                authentication.getName()));
    }

    // ==========================================
    // HIZMETI AKTIF HALE GETIR
    // ==========================================

    @Operation(
        summary = "Activate a barber service",
        description = """
            Activates the barber service identified
            by the provided service ID.

            Service ownership and status transition
            rules are handled by the service layer.

            Returns the updated service information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Service activated successfully"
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
    @PatchMapping("/services/{serviceId}/activate")
    public ResponseEntity<BarberServiceResponse>
            activateService(

                @Parameter(
                    description = "Unique ID of the barber service",
                    required = true,
                    example = "1"
                )
                @PathVariable Long serviceId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            barberServiceManagement.activateService(
                serviceId,
                authentication.getName()));
    }
}