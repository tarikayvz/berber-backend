package com.berberapp.controller;

import com.berberapp.config.OpenApiConfig;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(
    name = "Public System Information",
    description = """
        Public system information endpoints.

        Provides a simple endpoint for checking
        whether the BerberApp REST API is responding.

        Authentication is not required.
        """
)
public class HomeController {

    // ==========================================
    // CHECK API AVAILABILITY
    // GET /api/hello
    // ==========================================

    @Operation(
        summary = "Check API availability",
        description = """
            Returns a simple text message indicating
            that the BerberApp REST API is responding.

            This endpoint is publicly accessible.

            No authentication, JWT token or
            specific user role is required.

            This endpoint does not perform database
            or external dependency health checks.
            """
    )
    @SecurityRequirements
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "API is responding successfully",
            content = @Content(
                mediaType = "text/plain",
                schema = @Schema(
                    type = "string",
                    example = "Berber Randevu Sistemi calisiyor!"
                )
            )
        ),

        @ApiResponse(
            responseCode = "500",
            ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF
        )
    })
    @GetMapping("/api/hello")
    public String hello() {

        return "Berber Randevu Sistemi calisiyor!";
    }
}