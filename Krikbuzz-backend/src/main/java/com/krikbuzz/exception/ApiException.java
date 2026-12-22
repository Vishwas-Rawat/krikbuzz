package com.krikbuzz.exception;

import org.springframework.http.HttpStatus;

/** Throw this from a service to send a clean error with the right HTTP status. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
