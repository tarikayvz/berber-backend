package com.berberapp.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.berberapp.dto.EmployeeChangePasswordRequest;
import com.berberapp.exception.UnauthorizedException;
import com.berberapp.security.AuthenticatedUserPrincipal;
import com.berberapp.service.EmployeeAccountService;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeePasswordControllerTest {
    @Mock EmployeeAccountService service;
    @Test void shouldForwardAuthenticatedVersionAndReturn204() {
        var controller = new EmployeePasswordController(service);
        var request = new EmployeeChangePasswordRequest();
        var principal = new AuthenticatedUserPrincipal(1L,"employee@example.com","EMPLOYEE",3L);
        var response = controller.changePassword(request,principal);
        assertEquals(204,response.getStatusCode().value());
        assertNull(response.getBody());
        verify(service).changePassword(request,"employee@example.com",3L);
    }
    @Test void shouldRejectMissingPrincipal() {
        var controller = new EmployeePasswordController(service);
        assertThrows(UnauthorizedException.class, () -> controller.changePassword(new EmployeeChangePasswordRequest(),null));
        verifyNoInteractions(service);
    }
}
