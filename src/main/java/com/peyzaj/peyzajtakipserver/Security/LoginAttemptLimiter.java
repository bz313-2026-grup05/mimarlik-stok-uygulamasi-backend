package com.peyzaj.peyzajtakipserver.Security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Aynı adresten aynı hesaba art arda hatalı girişleri sınırlar. Anahtar IP içerdiği için bir saldırgan
 * başkasının hesabını dışarıdan kilitleyemez. Sayaçlar bellekte tutulur (tek sunucu varsayımı).
 */
@Component
public class LoginAttemptLimiter {

    static final int MAX_FAILURES = 5;
    private static final Duration LOCK = Duration.ofMinutes(15);
    private static final int CLEANUP_SIZE = 10_000;

    private record Attempts(int failures, Instant expiresAt) {
    }

    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

    public static String key(String email, String address) {
        return (email == null ? "" : email.trim().toLowerCase(Locale.ROOT)) + "|" + address;
    }

    public void check(String key) {
        Attempts a = attempts.get(key);
        if (a != null && a.failures() >= MAX_FAILURES && Instant.now().isBefore(a.expiresAt())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Çok fazla hatalı giriş denemesi. 15 dakika sonra tekrar deneyin.");
        }
    }

    public void failed(String key) {
        Instant now = Instant.now();
        if (attempts.size() > CLEANUP_SIZE) {
            attempts.values().removeIf(a -> now.isAfter(a.expiresAt()));
        }
        attempts.merge(key, new Attempts(1, now.plus(LOCK)), (old, first) -> now.isAfter(old.expiresAt())
                ? first : new Attempts(old.failures() + 1, now.plus(LOCK)));
    }

    public void succeeded(String key) {
        attempts.remove(key);
    }
}
