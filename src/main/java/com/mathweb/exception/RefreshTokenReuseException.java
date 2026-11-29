package com.mathweb.exception;

public class RefreshTokenReuseException extends BadRequestException {
    public RefreshTokenReuseException() {
        super("Refresh token has expired or been revoked");
    }
}
