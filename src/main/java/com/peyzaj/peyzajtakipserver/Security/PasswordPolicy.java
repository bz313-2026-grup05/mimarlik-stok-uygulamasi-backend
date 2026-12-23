package com.peyzaj.peyzajtakipserver.Security;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Yeni belirlenen şifrelerin kuralı; mobil uygulamadaki validatePassword ile aynıdır. */
public final class PasswordPolicy {

    public static final String MESSAGE = "Şifre 8-64 karakter olmalı, en az bir rakam içermeli ve boşluk içermemelidir.";

    private PasswordPolicy() {
    }

    public static boolean isValid(String password) {
        return password != null && password.length() >= 8 && password.length() <= 64
                && password.chars().noneMatch(Character::isWhitespace)
                && password.chars().anyMatch(c -> c >= '0' && c <= '9');
    }

    public static void require(String password) {
        if (!isValid(password)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MESSAGE);
        }
    }
}
