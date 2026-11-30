
package com.berberapp.dto;

public class LogoutResponse {

    // ==========================================
    // FIELDS
    // ==========================================

    private final String message;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public LogoutResponse(String message) {

        this.message = message;
    }

    // ==========================================
    // GETTER
    // ==========================================

    public String getMessage() {

        return message;
    }
}
