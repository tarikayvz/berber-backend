package com.berberapp.controller;

import com.berberapp.config.OpenApiConfig;

import java.util.List;

import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.berberapp.dto.BarberShopResponse;

import com.berberapp.service.BarberShopService;

@RestController
@RequestMapping("/api/barbershops")
@Tag(
    name = "Public Barber Shops",
    description = """
        Public barber shop discovery operations.

        Allows users to browse barber shops
        without authentication.

        No JWT token or specific role is required.
        """
)
public class BarberShopController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final BarberShopService
        barberShopService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public BarberShopController(
            BarberShopService barberShopService) {

        this.barberShopService = barberShopService;
    }

    // ==========================================
    // TUM ISLETMELERI LISTELE
    // ==========================================

    @Operation(
        summary = "Get all barber shops",
        description = """
            Returns the list of barber shops
            provided by the service layer.

            This endpoint is publicly accessible.

            Users can browse barber shops
            without creating an account or logging in.

            Authentication is not required.
            """
    )
    @SecurityRequirements
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Barber shops retrieved successfully"
        ),

        @ApiResponse(
            responseCode = "500",
            ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF
        )
    })
    @GetMapping
    public ResponseEntity<List<BarberShopResponse>>
            getAllBarberShops() {

        return ResponseEntity.ok(
            barberShopService.getAllBarberShops());
    }
}