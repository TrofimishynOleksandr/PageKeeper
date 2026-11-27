package com.bookreader.server.common;

import org.springframework.http.HttpStatus;

/** Business error that is translated into an HTTP response with the given status. */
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
