package com.hacisimsek.shipping.dto;

public class NotApplicableResponse {
    private final String status = "NOT_APPLICABLE";
    private final String message;

    public NotApplicableResponse(String message) {
        this.message = message;
    }

    public String getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }
}

// Made with Bob
