package com.peyzaj.peyzajtakipserver.exception;

/** Geçersiz istek / iş kuralı ihlali (HTTP 400). */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
