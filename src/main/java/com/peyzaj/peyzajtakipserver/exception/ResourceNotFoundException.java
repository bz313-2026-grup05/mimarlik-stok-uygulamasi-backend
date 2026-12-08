package com.peyzaj.peyzajtakipserver.exception;

/** İstenen kayıt bulunamadığında fırlatılır (HTTP 404). */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
