package com.berberapp.controller;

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

import com.berberapp.dto.BarberShopResponse;
import com.berberapp.dto.BarberShopUpdateRequest;

import com.berberapp.service.BarberOwnerService;

@RestController
@RequestMapping("/api/owner")
@Tag(
    name = "Owner Business Management",
    description = """
        Business management operations for barber owners.

        Allows authenticated business owners to list
        and update their own barber shops.

        All endpoints require the BARBER_OWNER role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class BarberOwnerController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final BarberOwnerService
        barberOwnerService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public BarberOwnerController(
            BarberOwnerService barberOwnerService) {

        this.barberOwnerService = barberOwnerService;
    }

    // ==========================================
    // KENDI ISLETMELERIMI GETIR
    // ==========================================

    @Operation(
        summary = "Get my barber shops",
        description = """
            Returns the barber shops belonging
            to the authenticated business owner.

            Owner identity is obtained from
            the authenticated security context.

            Business ownership checks are handled
            by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Barber shops retrieved successfully"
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
    @GetMapping("/shops")
    public ResponseEntity<List<BarberShopResponse>>
            getMyShops(

                @Parameter(hidden = true)
                Authentication authentication) {

        String email = authentication.getName();

        return ResponseEntity.ok(
            barberOwnerService.getMyShops(email));
    }

    // ==========================================
    // ISLETMEMI GUNCELLE
    // ==========================================

    @Operation(
        summary = "Update my barber shop",
        description = """
            Updates the barber shop identified
            by the provided shop ID.

            Updated business information must
            be provided in the request body.

            Business owners can only update
            their own barber shops.

            Owner identity is obtained from
            the authenticated security context.

            Business ownership and validation checks
            are handled by the service layer.

            Returns the updated barber shop information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Barber shop updated successfully"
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
            responseCode = "415",
            ref = OpenApiConfig.UNSUPPORTED_MEDIA_TYPE_REF
        )
    })
    @PutMapping("/shops/{id}")
    public ResponseEntity<BarberShopResponse>
            updateMyShop(

                @Parameter(
                    description = "Unique ID of the barber shop",
                    required = true,
                    example = "1"
                )
                @PathVariable Long id,

                @Valid @RequestBody
                BarberShopUpdateRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        String email = authentication.getName();

        BarberShopResponse response =
            barberOwnerService.updateMyShop(
                id,
                request,
                email);

        return ResponseEntity.ok(response);
    }
}