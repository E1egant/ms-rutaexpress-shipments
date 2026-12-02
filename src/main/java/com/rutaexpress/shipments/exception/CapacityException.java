package com.rutaexpress.shipments.exception;

import org.springframework.http.HttpStatus;

public class CapacityException extends RuntimeException {

    private final HttpStatus status;

    public CapacityException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
