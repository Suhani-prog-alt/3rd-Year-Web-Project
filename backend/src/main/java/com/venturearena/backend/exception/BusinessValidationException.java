package com.venturearena.backend.exception;

import org.springframework.http.HttpStatus;

public class BusinessValidationException extends ApiException {
    public BusinessValidationException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
