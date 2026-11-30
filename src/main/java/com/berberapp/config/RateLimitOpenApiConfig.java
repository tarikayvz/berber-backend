package com.berberapp.config;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;

@Configuration
public class RateLimitOpenApiConfig {

    @Bean
    public OpenApiCustomizer rateLimitOpenApiCustomizer() {

        return openApi -> {

            if (openApi.getPaths() == null) {
                return;
            }

            openApi.getPaths().forEach((path, pathItem) -> {

                if (!path.startsWith("/api/")) {
                    return;
                }

                pathItem.readOperations().forEach(operation -> {

                    if (operation.getResponses() != null) {

                        operation.getResponses().putIfAbsent(
                            "429",
                            createRateLimitResponse()
                        );
                    }
                });
            });
        };
    }

    private ApiResponse createRateLimitResponse() {

        ObjectSchema schema = new ObjectSchema();

        schema.addProperty(
            "status",
            new IntegerSchema().example(429)
        );

        schema.addProperty(
            "error",
            new StringSchema().example("Too Many Requests")
        );

        schema.addProperty(
            "code",
            new StringSchema().example("RATE_LIMIT_EXCEEDED")
        );

        schema.addProperty(
            "message",
            new StringSchema().example(
                "Cok fazla istek gonderildi."
            )
        );

        schema.addProperty(
            "path",
            new StringSchema().example("/api/auth/login")
        );

        Header retryAfter = new Header();

        retryAfter.setDescription(
            "Yeniden istek gondermeden once "
            + "beklenmesi gereken saniye."
        );

        retryAfter.setSchema(
            new IntegerSchema().example(60)
        );

        Header cacheControl = new Header();

        cacheControl.setDescription(
            "Rate limit yanitlari cache edilmez."
        );

        cacheControl.setSchema(
            new StringSchema().example("no-store")
        );

        return new ApiResponse()
            .description(
                "Too Many Requests - "
                + "Rate limit asildi."
            )
            .addHeaderObject("Retry-After", retryAfter)
            .addHeaderObject("Cache-Control", cacheControl)
            .content(
                new Content().addMediaType(
                    "application/json",
                    new MediaType().schema(schema)
                )
            );
    }
}