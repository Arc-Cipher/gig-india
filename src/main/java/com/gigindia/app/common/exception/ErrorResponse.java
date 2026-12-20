package com.gigindia.app.common.exception;

import lombok.Getter;

import java.time.Instant;
import java.util.Map;

@Getter
public class ErrorResponse {

    private final boolean success = false;
    private final String message;
    private final int status;
    private final String path;
    private final Instant timestamp = Instant.now();
    private final Map<String, String> fieldErrors;

    public ErrorResponse(String message, int status, String path) {
        this(message, status, path, null);
    }

    public ErrorResponse(String message, int status, String path, Map<String, String> fieldErrors) {
        this.message = message;
        this.status = status;
        this.path = path;
        this.fieldErrors = fieldErrors;
    }
}
