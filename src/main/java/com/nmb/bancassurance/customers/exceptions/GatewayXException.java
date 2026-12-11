package com.nmb.bancassurance.customers.exceptions;

import org.springframework.http.HttpStatus;

public class GatewayXException extends RuntimeException {
    private final HttpStatus status;

    public GatewayXException(String message) {
        this(message, HttpStatus.UNPROCESSABLE_ENTITY);
    }

    public GatewayXException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
