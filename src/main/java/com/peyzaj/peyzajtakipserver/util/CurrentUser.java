package com.peyzaj.peyzajtakipserver.util;

import com.peyzaj.peyzajtakipserver.entity.User;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/** Oturum açmış kullanıcının id'sini SecurityContext'ten okur. */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static Optional<Long> id() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof User user && user.getId() != null) {
            return Optional.of(user.getId());
        }
        return Optional.empty();
    }

    /** Oturum yoksa AuthenticationException fırlatır; GlobalExceptionHandler bunu 401'e çevirir. */
    public static Long requireId() {
        return id().orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Oturum açmanız gerekiyor."));
    }
}
