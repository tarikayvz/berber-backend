
package com.berberapp.exception;

import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;

import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;

import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger =
        LoggerFactory.getLogger(
            GlobalExceptionHandler.class);

    // ==========================================
    // ORTAK HATA CEVABI OLUSTUR
    // ==========================================

    private ResponseEntity<ApiErrorResponse> buildResponse(
            HttpStatusCode status,
            String code,
            String message,
            HttpServletRequest request,
            Map<String, String> validationErrors) {

        HttpStatus httpStatus =
            HttpStatus.resolve(status.value());

        String error = httpStatus != null
            ? httpStatus.getReasonPhrase()
            : "HTTP Error";

        ApiErrorResponse response =
            new ApiErrorResponse(
                status.value(),
                error,
                code,
                message,
                request.getRequestURI(),
                validationErrors);

        return ResponseEntity
            .status(status)
            .body(response);
    }

    // ==========================================
    // CUSTOM BUSINESS EXCEPTIONS
    // ==========================================

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiErrorResponse>
            handleBusinessException(
                BusinessException exception,
                HttpServletRequest request) {

        return buildResponse(
            exception.getStatus(),
            exception.getCode(),
            exception.getMessage(),
            request,
            Map.of());
    }


    // ==========================================
    // RESPONSE STATUS EXCEPTION
    // ==========================================

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiErrorResponse>
            handleResponseStatusException(
                ResponseStatusException exception,
                HttpServletRequest request) {

        HttpStatusCode status =
            exception.getStatusCode();

        HttpStatus httpStatus =
            HttpStatus.resolve(status.value());

        String code = httpStatus != null
            ? httpStatus.name()
            : "HTTP_ERROR";

        String message = exception.getReason();

        if (status.is5xxServerError()) {

            logger.error(
                "Sunucu hatasi: exceptionType={}",
                exception.getClass().getName());

            message = "Beklenmeyen bir sistem hatasi olustu";

        } else if (message == null || message.isBlank()) {

            message = "Islem gerceklestirilemedi";
        }

        return buildResponse(
            status,
            code,
            message,
            request,
            Map.of());
    }

    // ==========================================
    // VALIDATION HATALARI - @VALID
    // ==========================================

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse>
            handleValidationException(
                MethodArgumentNotValidException exception,
                HttpServletRequest request) {

        Map<String, String> errors =
            new LinkedHashMap<>();

        exception.getBindingResult()
            .getFieldErrors()
            .forEach(error -> {

                String message =
                    error.getDefaultMessage();

                errors.putIfAbsent(
                    error.getField(),
                    message != null
                        ? message
                        : "Gecersiz deger");
            });

        return buildResponse(
            HttpStatus.BAD_REQUEST,
            "VALIDATION_ERROR",
            "Gonderilen bilgiler gecersiz",
            request,
            errors);
    }

    // ==========================================
    // CONSTRAINT VALIDATION
    // ==========================================

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse>
            handleConstraintViolation(
                ConstraintViolationException exception,
                HttpServletRequest request) {

        Map<String, String> errors =
            new LinkedHashMap<>();

        exception.getConstraintViolations()
            .forEach(violation -> {

                errors.putIfAbsent(
                    violation.getPropertyPath().toString(),
                    violation.getMessage());
            });

        return buildResponse(
            HttpStatus.BAD_REQUEST,
            "CONSTRAINT_VIOLATION",
            "Dogrulama hatasi olustu",
            request,
            errors);
    }
    
    // ==========================================
    // METHOD VALIDATION HATALARI
    // ==========================================

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiErrorResponse>
            handleMethodValidationException(
                HandlerMethodValidationException exception,
                HttpServletRequest request) {

        // ==========================================
        // RETURN VALUE VALIDATION
        // ==========================================

        if (exception.isForReturnValue()) {

            logger.error(
                "Metot donus degeri dogrulama hatasi: exceptionType={}",
                exception.getClass().getName());

            return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_SERVER_ERROR",
                "Beklenmeyen bir sistem hatasi olustu",
                request,
                Map.of());
        }

        // ==========================================
        // REQUEST PARAMETER VALIDATION
        // ==========================================

        Map<String, String> errors =
            new LinkedHashMap<>();

        exception.getParameterValidationResults()
            .forEach(result -> {

                String parameterName =
                    result.getMethodParameter()
                        .getParameterName();

                if (parameterName == null
                        || parameterName.isBlank()) {

                    parameterName =
                        "arg" + result.getMethodParameter()
                            .getParameterIndex();
                }

                final String fieldName = parameterName;

                result.getResolvableErrors()
                    .forEach(error -> {

                        String message =
                            error.getDefaultMessage();

                        errors.putIfAbsent(
                            fieldName,
                            message != null
                                ? message
                                : "Gecersiz deger");
                    });
            });

        return buildResponse(
            HttpStatus.BAD_REQUEST,
            "METHOD_VALIDATION_ERROR",
            "Gonderilen parametreler gecersiz",
            request,
            errors);
    }

    // ==========================================
    // GECERSIZ JSON
    // ==========================================

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse>
            handleInvalidJson(
                HttpMessageNotReadableException exception,
                HttpServletRequest request) {

        return buildResponse(
            HttpStatus.BAD_REQUEST,
            "INVALID_JSON",
            "Istek govdesi okunamadi veya gecersiz",
            request,
            Map.of());
    }

    // ==========================================
    // EKSIK PARAMETRE
    // ==========================================

    @ExceptionHandler(
        MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorResponse>
            handleMissingParameter(
                MissingServletRequestParameterException exception,
                HttpServletRequest request) {

        return buildResponse(
            HttpStatus.BAD_REQUEST,
            "MISSING_PARAMETER",
            "Zorunlu parametre eksik: "
                + exception.getParameterName(),
            request,
            Map.of());
    }

    // ==========================================
    // PARAMETRE TIPI HATASI
    // ==========================================

    @ExceptionHandler(
        MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse>
            handleTypeMismatch(
                MethodArgumentTypeMismatchException exception,
                HttpServletRequest request) {

        return buildResponse(
            HttpStatus.BAD_REQUEST,
            "INVALID_PARAMETER",
            "Gecersiz parametre: "
                + exception.getName(),
            request,
            Map.of());
    }

    // ==========================================
    // VERITABANI BUTUNLUK HATALARI
    // ==========================================

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse>
            handleDataIntegrityViolation(
                DataIntegrityViolationException exception,
                HttpServletRequest request) {

        logger.warn(
            "Veritabani butunluk ihlali: exceptionType={}",
            exception.getClass().getName());

        return buildResponse(
            HttpStatus.CONFLICT,
            "DATA_INTEGRITY_VIOLATION",
            "Islem veri butunlugu nedeniyle tamamlanamadi",
            request,
            Map.of());
    }

    // ==========================================
    // KIMLIK DOGRULAMA HATASI
    // ==========================================

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse>
            handleAuthenticationException(
                AuthenticationException exception,
                HttpServletRequest request) {

        return buildResponse(
            HttpStatus.UNAUTHORIZED,
            "UNAUTHORIZED",
            "Kimlik dogrulamasi basarisiz",
            request,
            Map.of());
    }

    // ==========================================
    // YETKI HATASI
    // ==========================================

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse>
            handleAccessDenied(
                AccessDeniedException exception,
                HttpServletRequest request) {

        return buildResponse(
            HttpStatus.FORBIDDEN,
            "FORBIDDEN",
            "Bu islemi yapmaya yetkiniz yok",
            request,
            Map.of());
    }

    // ==========================================
    // ENDPOINT BULUNAMADI
    // ==========================================

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiErrorResponse>
            handleNotFound(
                NoResourceFoundException exception,
                HttpServletRequest request) {

        return buildResponse(
            HttpStatus.NOT_FOUND,
            "ENDPOINT_NOT_FOUND",
            "Istenen kaynak bulunamadi",
            request,
            Map.of());
    }

    // ==========================================
    // YANLIS HTTP METODU
    // ==========================================

    @ExceptionHandler(
        HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse>
            handleMethodNotSupported(
                HttpRequestMethodNotSupportedException exception,
                HttpServletRequest request) {

        ApiErrorResponse response =
            new ApiErrorResponse(
                405,
                "Method Not Allowed",
                "METHOD_NOT_ALLOWED",
                "Bu HTTP metodu desteklenmiyor",
                request.getRequestURI(),
                Map.of());

        return ResponseEntity
            .status(HttpStatus.METHOD_NOT_ALLOWED)
            .headers(exception.getHeaders())
            .body(response);
    }

    // ==========================================
    // DESTEKLENMEYEN ICERIK TIPI
    // ==========================================

    @ExceptionHandler(
        HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse>
            handleUnsupportedMediaType(
                HttpMediaTypeNotSupportedException exception,
                HttpServletRequest request) {

        ApiErrorResponse response =
            new ApiErrorResponse(
                415,
                "Unsupported Media Type",
                "UNSUPPORTED_MEDIA_TYPE",
                "Gonderilen icerik tipi desteklenmiyor",
                request.getRequestURI(),
                Map.of());

        return ResponseEntity
            .status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
            .headers(exception.getHeaders())
            .body(response);
    }

    // ==========================================
    // BEKLENMEYEN SISTEM HATALARI
    // ==========================================

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse>
            handleUnexpectedException(
                Exception exception,
                HttpServletRequest request) {

        logger.error(
            "Beklenmeyen sistem hatasi: exceptionType={}",
            exception.getClass().getName());

        return buildResponse(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "INTERNAL_SERVER_ERROR",
            "Beklenmeyen bir sistem hatasi olustu",
            request,
            Map.of());
    }
}
