package com.peyzaj.peyzajtakipserver.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/**
 * Controller metotlarındaki @PreAuthorize kontrollerini etkinleştirir.
 * Mevcut SecurityConfig'e dokunmamak için ayrı sınıf olarak tanımlandı.
 * Roller User#getAuthorities() içinde "ROLE_ADMIN" / "ROLE_STAFF" olarak üretilir.
 */
@Configuration
@EnableMethodSecurity
public class MethodSecurityConfig {
}
