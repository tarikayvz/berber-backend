package com.berberapp.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.berberapp.exception.ApiErrorResponse;

import io.swagger.v3.core.converter.ModelConverters;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;

import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;

import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;

import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.responses.ApiResponse;

@Configuration
public class OpenApiConfig {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String API_TITLE =
            "BerberApp REST API";

    private static final String API_VERSION =
            "1.0.0";

    public static final String SECURITY_SCHEME_NAME =
            "bearerAuth";

    private static final String ERROR_SCHEMA_REF =
            "#/components/schemas/ApiErrorResponse";

    private static final String RESPONSE_REF_PREFIX =
            "#/components/responses/";

    // ==========================================
    // COMMON RESPONSE REFERENCES
    // ==========================================

    public static final String BAD_REQUEST_REF =
            RESPONSE_REF_PREFIX + "BadRequest";

    public static final String UNAUTHORIZED_REF =
            RESPONSE_REF_PREFIX + "Unauthorized";

    public static final String FORBIDDEN_REF =
            RESPONSE_REF_PREFIX + "Forbidden";

    public static final String NOT_FOUND_REF =
            RESPONSE_REF_PREFIX + "NotFound";

    public static final String METHOD_NOT_ALLOWED_REF =
            RESPONSE_REF_PREFIX + "MethodNotAllowed";

    public static final String CONFLICT_REF =
            RESPONSE_REF_PREFIX + "Conflict";

    public static final String UNSUPPORTED_MEDIA_TYPE_REF =
            RESPONSE_REF_PREFIX + "UnsupportedMediaType";

    public static final String INTERNAL_SERVER_ERROR_REF =
            RESPONSE_REF_PREFIX + "InternalServerError";

    // ==========================================
    // API DESCRIPTION
    // ==========================================

    private static final String API_DESCRIPTION =
            """
            BerberApp REST API Documentation.

            Multi-tenant barber and salon management system.

            Core features:

            - Authentication and authorization
            - Business management
            - Employee management
            - Customer management
            - Service management
            - Appointment management
            - Working hours management
            - Employee leave request management
            - Notification management
            - Appointment reminders
            """;

    // ==========================================
    // OPENAPI CONFIGURATION
    // ==========================================

    @Bean
    public OpenAPI berberAppOpenAPI() {

        return new OpenAPI()

                .info(
                    new Info()
                        .title(API_TITLE)
                        .version(API_VERSION)
                        .description(API_DESCRIPTION)
                )

                .components(createComponents())

                .addSecurityItem(
                    new SecurityRequirement()
                        .addList(SECURITY_SCHEME_NAME)
                );
    }

    // ==========================================
    // OPENAPI COMPONENTS
    // ==========================================

    private Components createComponents() {

        Components components = new Components();

        components.addSecuritySchemes(
            SECURITY_SCHEME_NAME,
            createSecurityScheme());

        registerErrorSchemas(components);

        registerErrorResponses(components);

        return components;
    }

    // ==========================================
    // JWT SECURITY SCHEME
    // ==========================================

    private SecurityScheme createSecurityScheme() {

        return new SecurityScheme()

                .name(SECURITY_SCHEME_NAME)

                .type(SecurityScheme.Type.HTTP)

                .scheme("bearer")

                .bearerFormat("JWT")

                .description(
                    "Enter your JWT access token. "
                    + "Do not include the Bearer prefix."
                );
    }

    // ==========================================
    // REGISTER ERROR SCHEMAS
    // ==========================================

    private void registerErrorSchemas(
            Components components) {

        ModelConverters.getInstance()
            .read(ApiErrorResponse.class)
            .forEach((name, schema) ->
                components.addSchemas(name, schema));
    }

    // ==========================================
    // REGISTER COMMON ERROR RESPONSES
    // ==========================================

    private void registerErrorResponses(
            Components components) {

        components.addResponses(
            "BadRequest",
            createBadRequestResponse());

        components.addResponses(
            "Unauthorized",
            createUnauthorizedResponse());

        components.addResponses(
            "Forbidden",
            createForbiddenResponse());

        components.addResponses(
            "NotFound",
            createNotFoundResponse());

        components.addResponses(
            "MethodNotAllowed",
            createMethodNotAllowedResponse());

        components.addResponses(
            "Conflict",
            createConflictResponse());

        components.addResponses(
            "UnsupportedMediaType",
            createUnsupportedMediaTypeResponse());

        components.addResponses(
            "InternalServerError",
            createInternalServerErrorResponse());
    }

    // ==========================================
    // 400 BAD REQUEST
    // ==========================================

    private ApiResponse createBadRequestResponse() {

        MediaType mediaType = createErrorMediaType();

        mediaType.addExamples(
            "ValidationError",
            createErrorExample(
                "DTO validation error",
                400,
                "Bad Request",
                "VALIDATION_ERROR",
                "Gonderilen bilgiler gecersiz",
                "/api/customer/appointments",
                Map.of(
                    "employeeId",
                    "Calisan ID zorunludur"
                )
            )
        );

        mediaType.addExamples(
            "ConstraintViolation",
            createErrorExample(
                "Constraint validation error",
                400,
                "Bad Request",
                "CONSTRAINT_VIOLATION",
                "Dogrulama hatasi olustu",
                "/api/owner/employees",
                Map.of(
                    "getEmployees.shopId",
                    "1 veya daha buyuk olmalidir"
                )
            )
        );

        mediaType.addExamples(
            "MethodValidationError",
            createErrorExample(
                "Method parameter validation error",
                400,
                "Bad Request",
                "METHOD_VALIDATION_ERROR",
                "Gonderilen parametreler gecersiz",
                "/api/owner/employees",
                Map.of(
                    "shopId",
                    "1 veya daha buyuk olmalidir"
                )
            )
        );

        mediaType.addExamples(
            "InvalidJson",
            createErrorExample(
                "Invalid request body",
                400,
                "Bad Request",
                "INVALID_JSON",
                "Istek govdesi okunamadi veya gecersiz",
                "/api/customer/appointments",
                Map.of()
            )
        );

        mediaType.addExamples(
            "MissingParameter",
            createErrorExample(
                "Missing required parameter",
                400,
                "Bad Request",
                "MISSING_PARAMETER",
                "Zorunlu parametre eksik: startDate",
                "/api/owner/appointments/shop/1",
                Map.of()
            )
        );

        mediaType.addExamples(
            "InvalidParameter",
            createErrorExample(
                "Invalid parameter type",
                400,
                "Bad Request",
                "INVALID_PARAMETER",
                "Gecersiz parametre: shopId",
                "/api/owner/appointments/shop/abc",
                Map.of()
            )
        );

        return createResponse(
            """
            Invalid request, validation failure,
            missing parameter, invalid parameter type,
            malformed request body or business rule violation
            reported as HTTP 400.
            """,
            mediaType);
    }

    // ==========================================
    // 401 UNAUTHORIZED
    // ==========================================

    private ApiResponse createUnauthorizedResponse() {

        MediaType mediaType = createErrorMediaType();

        mediaType.addExamples(
            "AuthenticationRequired",
            createErrorExample(
                "Missing or invalid authentication",
                401,
                "Unauthorized",
                "UNAUTHORIZED",
                "Kimlik dogrulamasi gerekli veya token gecersiz",
                "/api/admin/applications",
                Map.of()
            )
        );

        mediaType.addExamples(
            "AuthenticationFailed",
            createErrorExample(
                "Authentication failure",
                401,
                "Unauthorized",
                "UNAUTHORIZED",
                "Kimlik dogrulamasi basarisiz",
                "/api/auth/login",
                Map.of()
            )
        );

        return createResponse(
            "Authentication is required or has failed.",
            mediaType)

            .addHeaderObject(
                "WWW-Authenticate",
                new Header()

                    .description(
                        "Bearer authentication challenge "
                        + "returned by the security entry point."
                    )

                    .schema(
                        new StringSchema()
                            .example("Bearer")
                    )
            );
    }

    // ==========================================
    // 403 FORBIDDEN
    // ==========================================

    private ApiResponse createForbiddenResponse() {

        MediaType mediaType = createErrorMediaType();

        mediaType.addExamples(
            "AccessDenied",
            createErrorExample(
                "Insufficient permissions",
                403,
                "Forbidden",
                "FORBIDDEN",
                "Bu islemi gerceklestirmek icin yetkiniz yok",
                "/api/admin/applications",
                Map.of()
            )
        );

        mediaType.addExamples(
            "ApplicationAccessDenied",
            createErrorExample(
                "Application-level access denied",
                403,
                "Forbidden",
                "FORBIDDEN",
                "Bu islemi yapmaya yetkiniz yok",
                "/api/owner/leave-requests",
                Map.of()
            )
        );

        return createResponse(
            """
            Access denied. The authenticated user
            does not have the required permissions.
            """,
            mediaType);
    }

    // ==========================================
    // 404 NOT FOUND
    // ==========================================

    private ApiResponse createNotFoundResponse() {

        MediaType mediaType = createErrorMediaType();

        mediaType.addExamples(
            "EndpointNotFound",
            createErrorExample(
                "Requested resource not found",
                404,
                "Not Found",
                "ENDPOINT_NOT_FOUND",
                "Istenen kaynak bulunamadi",
                "/api/example",
                Map.of()
            )
        );

        return createResponse(
            """
            The requested resource could not be found.
            Application-specific error codes may vary.
            """,
            mediaType);
    }

    // ==========================================
    // 405 METHOD NOT ALLOWED
    // ==========================================

    private ApiResponse createMethodNotAllowedResponse() {

        MediaType mediaType = createErrorMediaType();

        mediaType.addExamples(
            "MethodNotAllowed",
            createErrorExample(
                "Unsupported HTTP method",
                405,
                "Method Not Allowed",
                "METHOD_NOT_ALLOWED",
                "Bu HTTP metodu desteklenmiyor",
                "/api/barbershops",
                Map.of()
            )
        );

        return createResponse(
            "The HTTP method is not supported.",
            mediaType)

            .addHeaderObject(
                "Allow",
                new Header()

                    .description(
                        "Supported HTTP methods "
                        + "for the requested resource."
                    )

                    .schema(
                        new StringSchema()
                            .example("GET")
                    )
            );
    }

    // ==========================================
    // 409 CONFLICT
    // ==========================================

    private ApiResponse createConflictResponse() {

        MediaType mediaType = createErrorMediaType();

        mediaType.addExamples(
            "DataIntegrityViolation",
            createErrorExample(
                "Database integrity violation",
                409,
                "Conflict",
                "DATA_INTEGRITY_VIOLATION",
                "Islem veri butunlugu nedeniyle tamamlanamadi",
                "/api/customer/appointments",
                Map.of()
            )
        );

        return createResponse(
            """
            The operation conflicts with the current
            resource state, a business rule or a
            database integrity constraint.
            """,
            mediaType);
    }

    // ==========================================
    // 415 UNSUPPORTED MEDIA TYPE
    // ==========================================

    private ApiResponse
            createUnsupportedMediaTypeResponse() {

        MediaType mediaType = createErrorMediaType();

        mediaType.addExamples(
            "UnsupportedMediaType",
            createErrorExample(
                "Unsupported request content type",
                415,
                "Unsupported Media Type",
                "UNSUPPORTED_MEDIA_TYPE",
                "Gonderilen icerik tipi desteklenmiyor",
                "/api/customer/appointments",
                Map.of()
            )
        );

        return createResponse(
            "The request content type is not supported.",
            mediaType);
    }

    // ==========================================
    // 500 INTERNAL SERVER ERROR
    // ==========================================

    private ApiResponse
            createInternalServerErrorResponse() {

        MediaType mediaType = createErrorMediaType();

        mediaType.addExamples(
            "InternalServerError",
            createErrorExample(
                "Unexpected server error",
                500,
                "Internal Server Error",
                "INTERNAL_SERVER_ERROR",
                "Beklenmeyen bir sistem hatasi olustu",
                "/api/customer/appointments",
                Map.of()
            )
        );

        return createResponse(
            """
            An unexpected server error occurred.
            Internal implementation details are not exposed.
            """,
            mediaType);
    }

    // ==========================================
    // COMMON ERROR MEDIA TYPE
    // ==========================================

    private MediaType createErrorMediaType() {

        return new MediaType()

                .schema(
                    new Schema<>()
                        .$ref(ERROR_SCHEMA_REF)
                );
    }

    // ==========================================
    // COMMON RESPONSE BUILDER
    // ==========================================

    private ApiResponse createResponse(
            String description,
            MediaType mediaType) {

        return new ApiResponse()

                .description(description)

                .content(
                    new Content()
                        .addMediaType(
                            "application/json",
                            mediaType
                        )
                );
    }

    // ==========================================
    // COMMON ERROR EXAMPLE BUILDER
    // ==========================================

    private Example createErrorExample(
            String summary,
            int status,
            String error,
            String code,
            String message,
            String path,
            Map<String, String> validationErrors) {

        Map<String, Object> response =
            new LinkedHashMap<>();

        response.put(
            "timestamp",
            "2026-11-26T23:40:00+03:00");

        response.put("status", status);

        response.put("error", error);

        response.put("code", code);

        response.put("message", message);

        response.put("path", path);

        response.put(
            "validationErrors",
            validationErrors);

        return new Example()

                .summary(summary)
                .description("Illustrative shared error example. The path and "
                    + "validation fields refer to the example request; actual "
                    + "values depend on the operation and request.")
                .value(response);
    }
}