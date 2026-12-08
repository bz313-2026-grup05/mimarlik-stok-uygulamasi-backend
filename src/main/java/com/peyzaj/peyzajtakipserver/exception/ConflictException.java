package com.peyzaj.peyzajtakipserver.exception;

/** İş kuralı çakışmalarında fırlatılır: benzersizlik ihlali, bağlı kayıt varken silme vb. (HTTP 409). */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
