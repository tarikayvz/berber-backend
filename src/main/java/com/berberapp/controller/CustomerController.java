package com.berberapp.controller;

import java.util.Map;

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

@RestController
@RequestMapping("/api/customer")
@Tag(
    name = "Customer Profile",
    description = """
        Customer profile operations.

        Allows authenticated customers to retrieve
        their current identity and granted authorities.

        All endpoints require the CUSTOMER role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class CustomerController {

    // ==========================================
    // MUSTERI PROFILINI GETIR
    // ==========================================

    @Operation(
        summary = "Get my customer profile",
        description = """
            Returns basic profile information
            for the authenticated customer.

            The response includes a welcome message,
            customer email and granted authorities.

            Customer identity and authorities are
            obtained from the authenticated
            security context.

            Required role: CUSTOMER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Customer profile retrieved successfully"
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
    @GetMapping("/profile")
    public Map<String, Object> getProfile(

            @Parameter(hidden = true)
            Authentication authentication) {

        return Map.of(
            "message", "Musteri paneline hos geldiniz",
            "email", authentication.getName(),
            "roles", authentication.getAuthorities()
        );
    }
}