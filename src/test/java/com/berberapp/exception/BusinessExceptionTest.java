
package com.berberapp.exception;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class BusinessExceptionTest {

    @Test
    void shouldCreateBadRequestException() {

        BadRequestException exception =
            new BadRequestException(
                "Gecersiz istek");

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatus());

        assertEquals(
            "BAD_REQUEST",
            exception.getCode());

        assertEquals(
            "Gecersiz istek",
            exception.getMessage());
    }

    @Test
    void shouldCreateUnauthorizedException() {

        UnauthorizedException exception =
            new UnauthorizedException(
                "INVALID_CREDENTIALS",
                "E-posta veya sifre hatali");

        assertEquals(
            HttpStatus.UNAUTHORIZED,
            exception.getStatus());

        assertEquals(
            "INVALID_CREDENTIALS",
            exception.getCode());
    }

    @Test
    void shouldCreateForbiddenException() {

        ForbiddenException exception =
            new ForbiddenException(
                "Yetkiniz yok");

        assertEquals(
            HttpStatus.FORBIDDEN,
            exception.getStatus());

        assertEquals(
            "FORBIDDEN",
            exception.getCode());
    }

    @Test
    void shouldCreateResourceNotFoundException() {

        ResourceNotFoundException exception =
            new ResourceNotFoundException(
                "EMPLOYEE_NOT_FOUND",
                "Calisan bulunamadi");

        assertEquals(
            HttpStatus.NOT_FOUND,
            exception.getStatus());

        assertEquals(
            "EMPLOYEE_NOT_FOUND",
            exception.getCode());

        assertEquals(
            "Calisan bulunamadi",
            exception.getMessage());
    }

    @Test
    void shouldCreateConflictException() {

        ConflictException exception =
            new ConflictException(
                "APPOINTMENT_CONFLICT",
                "Randevu cakismasi");

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatus());

        assertEquals(
            "APPOINTMENT_CONFLICT",
            exception.getCode());
    }

    @Test
    void shouldUseDefaultConflictCode() {

        ConflictException exception =
            new ConflictException(
                "Islem cakismasi");

        assertEquals(
            "CONFLICT",
            exception.getCode());
    }

    @Test
    void shouldExtendRuntimeException() {

        BusinessException exception =
            new ConflictException(
                "Test hatasi");

        assertInstanceOf(
            RuntimeException.class,
            exception);
    }

    @Test
    void shouldCatchUsingParentException() {

        BusinessException exception =
            assertThrows(
                BusinessException.class,
                () -> {

                    throw new ConflictException(
                        "APPOINTMENT_CONFLICT",
                        "Randevu cakismasi");
                });

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatus());

        assertEquals(
            "APPOINTMENT_CONFLICT",
            exception.getCode());

        assertEquals(
            "Randevu cakismasi",
            exception.getMessage());
    }
}
