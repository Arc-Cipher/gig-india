package com.gigindia.app.common.exception;

/** e.g. email already registered, duplicate review on same order */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
