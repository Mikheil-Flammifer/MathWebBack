package com.mathweb.exception;

import org.springframework.http.HttpStatus;

public class SecurityStateUnavailableException extends AppException {
    public SecurityStateUnavailableException() {
        super("Security service temporarily unavailable. Please try again.", HttpStatus.SERVICE_UNAVAILABLE);
    }
}
