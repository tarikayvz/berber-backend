package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.berberapp.entity.User;
import com.berberapp.enums.AppointmentStatus;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.UnauthorizedException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.ConflictException;

import com.berberapp.repository.UserRepository;
import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Transactional
@Import(GlobalExceptionApiIntegrationTest
        .ExceptionTestConfiguration.class)
class GlobalExceptionApiIntegrationTest
        extends BaseIntegrationTest {

    private static final String TEST_URL =
            "/api/customer/test-errors";

    private static final String PASSWORD =
            "GucluSifre123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private String customerToken;

    private String ownerToken;

    // ==========================================
    // TEST CONTROLLER CONFIGURATION
    // ==========================================

    @TestConfiguration(proxyBeanMethods = false)
    static class ExceptionTestConfiguration {

        @Bean
        ExceptionTestController exceptionTestController() {

            return new ExceptionTestController();
        }
    }

    // ==========================================
    // SADECE TEST ORTAMINDA KULLANILAN CONTROLLER
    // ==========================================

    @RestController
    @RequestMapping(TEST_URL)
    static class ExceptionTestController {

        @GetMapping("/bad-request")
        public void badRequest() {

            throw new BadRequestException(
                    "TEST_BAD_REQUEST",
                    "Test bad request hatasi");
        }

        @GetMapping("/unauthorized")
        public void unauthorized() {

            throw new UnauthorizedException(
                    "TEST_UNAUTHORIZED",
                    "Test unauthorized hatasi");
        }

        @GetMapping("/forbidden")
        public void forbidden() {

            throw new ForbiddenException(
                    "TEST_FORBIDDEN",
                    "Test forbidden hatasi");
        }

        @GetMapping("/not-found")
        public void notFound() {

            throw new ResourceNotFoundException(
                    "TEST_NOT_FOUND",
                    "Test not found hatasi");
        }

        @GetMapping("/conflict")
        public void conflict() {

            throw new ConflictException(
                    "TEST_CONFLICT",
                    "Test conflict hatasi");
        }

        @PostMapping(
                value = "/validation",
                consumes = MediaType.APPLICATION_JSON_VALUE)
        public String validation(
                @Valid @RequestBody TestValidationRequest request) {

            return "OK";
        }

        @GetMapping("/parameter")
        public String parameter(
                @RequestParam("id") Long id) {

            return id.toString();
        }

        @GetMapping("/date")
        public String date(
                @RequestParam("date")
                @DateTimeFormat(
                        iso = DateTimeFormat.ISO.DATE)
                LocalDate date) {

            return date.toString();
        }

        @GetMapping("/status")
        public String appointmentStatus(
                @RequestParam("status")
                AppointmentStatus status) {

            return status.name();
        }

        @GetMapping("/database-error")
        public void databaseError() {

            throw new DataIntegrityViolationException(
                    "Internal database constraint details");
        }

        @GetMapping("/internal-error")
        public void internalError() {

            throw new IllegalStateException(
                    "Internal server error details");
        }

        @GetMapping("/sensitive-error")
        public void sensitiveError() {

            throw new RuntimeException(
                    "password=SECRET_TEST_PASSWORD");
        }

        @GetMapping("/response-status")
        public void responseStatus() {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Legacy bad request");
        }
    }

    // ==========================================
    // TEST VALIDATION DTO
    // ==========================================

    public record TestValidationRequest(

            @NotBlank(message = "Isim zorunludur")
            String name,

            @NotNull(message = "Yas zorunludur")
            @Positive(message = "Yas pozitif olmalidir")
            Integer age

    ) {
    }

    // ==========================================
    // TEST VERILERINI HAZIRLA
    // ==========================================

    @BeforeEach
    void setUp() {

        User customer = createUser(
                "Test Musteri",
                "CUSTOMER");

        User owner = createUser(
                "Test Berber Sahibi",
                "BARBER_OWNER");

        customerToken =
                jwtService.generateToken(customer);

        ownerToken =
                jwtService.generateToken(owner);
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private User createUser(
            String name,
            String role) {

        User user = new User();

        user.setName(name);

        user.setEmail(
                UUID.randomUUID() + "@example.com");

        user.setPassword(
                passwordEncoder.encode(PASSWORD));

        user.setPhone("05551234567");

        user.setRole(role);

        return userRepository.saveAndFlush(user);
    }

    private String bearer(String token) {

        return "Bearer " + token;
    }

    private ResultActions requestError(String endpoint)
            throws Exception {

        return mockMvc.perform(
                get(TEST_URL + endpoint)
                        .header(
                                "Authorization",
                                bearer(customerToken)));
    }

    private ResultActions requestValidation(String json)
            throws Exception {

        return mockMvc.perform(
                post(TEST_URL + "/validation")
                        .header(
                                "Authorization",
                                bearer(customerToken))
                        .contentType(
                                MediaType.APPLICATION_JSON)
                        .content(json));
    }

    private void assertError(
            ResultActions result,
            int expectedStatus,
            String expectedCode,
            String expectedPath)
            throws Exception {

        result
                .andExpect(status().is(expectedStatus))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp")
                        .isNotEmpty())
                .andExpect(jsonPath("$.status")
                        .value(expectedStatus))
                .andExpect(jsonPath("$.error")
                        .isNotEmpty())
                .andExpect(jsonPath("$.code")
                        .value(expectedCode))
                .andExpect(jsonPath("$.message")
                        .isNotEmpty())
                .andExpect(jsonPath("$.path")
                        .value(expectedPath))
                .andExpect(jsonPath("$.validationErrors")
                        .isMap());
    }

    // ==========================================
    // 1. BAD REQUEST EXCEPTION
    // ==========================================

    @Test
    void shouldHandleBadRequestException()
            throws Exception {

        ResultActions result =
                requestError("/bad-request");

        assertError(
                result,
                400,
                "TEST_BAD_REQUEST",
                TEST_URL + "/bad-request");

        result.andExpect(jsonPath("$.message")
                .value("Test bad request hatasi"));
    }

    // ==========================================
    // 2. UNAUTHORIZED EXCEPTION
    // ==========================================

    @Test
    void shouldHandleUnauthorizedException()
            throws Exception {

        assertError(
                requestError("/unauthorized"),
                401,
                "TEST_UNAUTHORIZED",
                TEST_URL + "/unauthorized");
    }

    // ==========================================
    // 3. FORBIDDEN EXCEPTION
    // ==========================================

    @Test
    void shouldHandleForbiddenException()
            throws Exception {

        assertError(
                requestError("/forbidden"),
                403,
                "TEST_FORBIDDEN",
                TEST_URL + "/forbidden");
    }

    // ==========================================
    // 4. RESOURCE NOT FOUND EXCEPTION
    // ==========================================

    @Test
    void shouldHandleResourceNotFoundException()
            throws Exception {

        assertError(
                requestError("/not-found"),
                404,
                "TEST_NOT_FOUND",
                TEST_URL + "/not-found");
    }

    // ==========================================
    // 5. CONFLICT EXCEPTION
    // ==========================================

    @Test
    void shouldHandleConflictException()
            throws Exception {

        assertError(
                requestError("/conflict"),
                409,
                "TEST_CONFLICT",
                TEST_URL + "/conflict");
    }

    // ==========================================
    // 6. BOZUK JSON
    // ==========================================

    @Test
    void shouldHandleMalformedJson()
            throws Exception {

        assertError(
                requestValidation("{ invalid json"),
                400,
                "INVALID_JSON",
                TEST_URL + "/validation");
    }

    // ==========================================
    // 7. EKSIK REQUEST BODY
    // ==========================================

    @Test
    void shouldHandleMissingRequestBody()
            throws Exception {

        ResultActions result = mockMvc.perform(
                post(TEST_URL + "/validation")
                        .header(
                                "Authorization",
                                bearer(customerToken))
                        .contentType(
                                MediaType.APPLICATION_JSON));

        assertError(
                result,
                400,
                "INVALID_JSON",
                TEST_URL + "/validation");
    }

    // ==========================================
    // 8. ALAN VALIDATION HATASI
    // ==========================================

    @Test
    void shouldHandleFieldValidationError()
            throws Exception {

        String json = """
                {
                    "name": "",
                    "age": 25
                }
                """;

        ResultActions result =
                requestValidation(json);

        assertError(
                result,
                400,
                "VALIDATION_ERROR",
                TEST_URL + "/validation");

        result.andExpect(
                jsonPath("$.validationErrors.name")
                        .value("Isim zorunludur"));
    }

    // ==========================================
    // 9. BIRDEN FAZLA VALIDATION HATASI
    // ==========================================

    @Test
    void shouldHandleMultipleValidationErrors()
            throws Exception {

        String json = """
                {
                    "name": "",
                    "age": -5
                }
                """;

        ResultActions result =
                requestValidation(json);

        assertError(
                result,
                400,
                "VALIDATION_ERROR",
                TEST_URL + "/validation");

        result
                .andExpect(
                        jsonPath("$.validationErrors.name")
                                .value("Isim zorunludur"))
                .andExpect(
                        jsonPath("$.validationErrors.age")
                                .value("Yas pozitif olmalidir"));
    }

    // ==========================================
    // 10. EKSIK QUERY PARAMETRESI
    // ==========================================

    @Test
    void shouldHandleMissingRequestParameter()
            throws Exception {

        assertError(
                requestError("/parameter"),
                400,
                "MISSING_PARAMETER",
                TEST_URL + "/parameter");
    }

    // ==========================================
    // 11. GECERSIZ SAYISAL PARAMETRE
    // ==========================================

    @Test
    void shouldHandleInvalidNumericParameter()
            throws Exception {

        ResultActions result = mockMvc.perform(
                get(TEST_URL + "/parameter")
                        .header(
                                "Authorization",
                                bearer(customerToken))
                        .param("id", "abc"));

        assertError(
                result,
                400,
                "INVALID_PARAMETER",
                TEST_URL + "/parameter");
    }

    // ==========================================
    // 12. GECERSIZ TARIH PARAMETRESI
    // ==========================================

    @Test
    void shouldHandleInvalidDateParameter()
            throws Exception {

        ResultActions result = mockMvc.perform(
                get(TEST_URL + "/date")
                        .header(
                                "Authorization",
                                bearer(customerToken))
                        .param("date", "invalid-date"));

        assertError(
                result,
                400,
                "INVALID_PARAMETER",
                TEST_URL + "/date");
    }

    // ==========================================
    // 13. GECERSIZ ENUM PARAMETRESI
    // ==========================================

    @Test
    void shouldHandleInvalidEnumParameter()
            throws Exception {

        ResultActions result = mockMvc.perform(
                get(TEST_URL + "/status")
                        .header(
                                "Authorization",
                                bearer(customerToken))
                        .param("status", "UNKNOWN_STATUS"));

        assertError(
                result,
                400,
                "INVALID_PARAMETER",
                TEST_URL + "/status");
    }

    // ==========================================
    // 14. DESTEKLENMEYEN HTTP METODU
    // ==========================================

    @Test
    void shouldHandleUnsupportedHttpMethod()
            throws Exception {

        mockMvc.perform(
                post(TEST_URL + "/bad-request")
                        .header(
                                "Authorization",
                                bearer(customerToken)))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status")
                        .value(405))
                .andExpect(jsonPath("$.code")
                        .isNotEmpty())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.path")
                        .value(TEST_URL + "/bad-request"));
    }

    // ==========================================
    // 15. DESTEKLENMEYEN CONTENT TYPE
    // ==========================================

    @Test
    void shouldHandleUnsupportedMediaType()
            throws Exception {

        mockMvc.perform(
                post(TEST_URL + "/validation")
                        .header(
                                "Authorization",
                                bearer(customerToken))
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status")
                        .value(415))
                .andExpect(jsonPath("$.code")
                        .isNotEmpty());
    }

    // ==========================================
    // 16. OLMAYAN ENDPOINT
    // ==========================================

    @Test
    void shouldHandleUnknownEndpoint()
            throws Exception {

        assertError(
                requestError("/unknown-endpoint"),
                404,
                "ENDPOINT_NOT_FOUND",
                TEST_URL + "/unknown-endpoint");
    }

    // ==========================================
    // 17. VERITABANI BUTUNLUK HATASI
    // ==========================================

    @Test
    void shouldHandleDataIntegrityViolation()
            throws Exception {

        ResultActions result =
                requestError("/database-error");

        assertError(
                result,
                409,
                "DATA_INTEGRITY_VIOLATION",
                TEST_URL + "/database-error");

        result.andExpect(content().string(
                org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString(
                                "Internal database constraint details"))));
    }

    // ==========================================
    // 18. BEKLENMEYEN SUNUCU HATASI
    // ==========================================

    @Test
    void shouldHandleUnexpectedException()
            throws Exception {

        requestError("/internal-error")
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status")
                        .value(500))
                .andExpect(jsonPath("$.code")
                        .isNotEmpty())
                .andExpect(jsonPath("$.message")
                        .isNotEmpty())
                .andExpect(jsonPath("$.path")
                        .value(TEST_URL + "/internal-error"))
                .andExpect(content().string(
                        org.hamcrest.Matchers.not(
                                org.hamcrest.Matchers.containsString(
                                        "Internal server error details"))));
    }

    // ==========================================
    // 19. HASSAS BILGILERIN GIZLENMESI
    // ==========================================

    @Test
    void shouldNotExposeSensitiveExceptionDetails()
            throws Exception {

        requestError("/sensitive-error")
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(
                        org.hamcrest.Matchers.not(
                                org.hamcrest.Matchers.containsString(
                                        "SECRET_TEST_PASSWORD"))))
                .andExpect(jsonPath("$.trace")
                        .doesNotExist())
                .andExpect(jsonPath("$.stackTrace")
                        .doesNotExist())
                .andExpect(jsonPath("$.exception")
                        .doesNotExist());
    }

    // ==========================================
    // 20. RESPONSE STATUS EXCEPTION
    // ==========================================

    @Test
    void shouldHandleLegacyResponseStatusException()
            throws Exception {

        ResultActions result =
                requestError("/response-status");

        assertError(
                result,
                400,
                "BAD_REQUEST",
                TEST_URL + "/response-status");

        result.andExpect(jsonPath("$.message")
                .value("Legacy bad request"));
    }

    // ==========================================
    // 21. STANDART JSON HATA FORMATI
    // ==========================================

    @Test
    void shouldReturnStandardErrorResponse()
            throws Exception {

        requestError("/bad-request")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp")
                        .isString())
                .andExpect(jsonPath("$.status")
                        .isNumber())
                .andExpect(jsonPath("$.error")
                        .value("Bad Request"))
                .andExpect(jsonPath("$.code")
                        .isString())
                .andExpect(jsonPath("$.message")
                        .isString())
                .andExpect(jsonPath("$.path")
                        .isString())
                .andExpect(jsonPath("$.validationErrors")
                        .isMap())
                .andExpect(jsonPath("$.validationErrors")
                        .isEmpty());
    }

    // ==========================================
    // 22. TIMESTAMP KONTROLU
    // ==========================================

    @Test
    void shouldReturnValidErrorTimestamp()
            throws Exception {

        OffsetDateTime beforeRequest =
                OffsetDateTime.now(
                        ZoneId.of("Europe/Istanbul"))
                        .minusSeconds(1);

        requestError("/bad-request")
                .andExpect(status().isBadRequest())
                .andExpect(result -> {

                    String body = result.getResponse()
                            .getContentAsString();

                    String timestamp =
                            com.jayway.jsonpath.JsonPath
                                    .read(body, "$.timestamp");

                    OffsetDateTime parsedTimestamp =
                            OffsetDateTime.parse(timestamp);

                    OffsetDateTime afterRequest =
                            OffsetDateTime.now(
                                    ZoneId.of("Europe/Istanbul"))
                                    .plusSeconds(1);

                    assertFalse(
                            parsedTimestamp.isBefore(
                                    beforeRequest));

                    assertFalse(
                            parsedTimestamp.isAfter(
                                    afterRequest));

                    assertEquals(
                            beforeRequest.getOffset(),
                            parsedTimestamp.getOffset());
                });
    }

    // ==========================================
    // 23. HATA ENDPOINT YOLU
    // ==========================================

    @Test
    void shouldReturnCorrectErrorPath()
            throws Exception {

        mockMvc.perform(
                get(TEST_URL + "/parameter")
                        .header(
                                "Authorization",
                                bearer(customerToken))
                        .param("id", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.path")
                        .value(TEST_URL + "/parameter"));
    }

    // ==========================================
    // 24. TOKEN OLMADAN ISTEK
    // ==========================================

    @Test
    void shouldReturnStandardUnauthorizedError()
            throws Exception {

        mockMvc.perform(
                get(TEST_URL + "/bad-request"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp")
                        .isNotEmpty())
                .andExpect(jsonPath("$.status")
                        .value(401))
                .andExpect(jsonPath("$.error")
                        .isNotEmpty())
                .andExpect(jsonPath("$.code")
                        .isNotEmpty())
                .andExpect(jsonPath("$.message")
                        .isNotEmpty())
                .andExpect(jsonPath("$.path")
                        .value(TEST_URL + "/bad-request"))
                .andExpect(jsonPath("$.validationErrors")
                        .isMap());
    }

    // ==========================================
    // 25. YETKISIZ ROL
    // ==========================================

    @Test
    void shouldReturnStandardForbiddenError()
            throws Exception {

        mockMvc.perform(
                get(TEST_URL + "/bad-request")
                        .header(
                                "Authorization",
                                bearer(ownerToken)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp")
                        .isNotEmpty())
                .andExpect(jsonPath("$.status")
                        .value(403))
                .andExpect(jsonPath("$.error")
                        .isNotEmpty())
                .andExpect(jsonPath("$.code")
                        .isNotEmpty())
                .andExpect(jsonPath("$.message")
                        .isNotEmpty())
                .andExpect(jsonPath("$.path")
                        .value(TEST_URL + "/bad-request"))
                .andExpect(jsonPath("$.validationErrors")
                        .isMap());
    }
}