package com.peyzaj.peyzajtakipserver.controller;

import com.peyzaj.peyzajtakipserver.Dtos.AuthResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.LoginRequestDto;
import com.peyzaj.peyzajtakipserver.Security.LoginAttemptLimiter;
import com.peyzaj.peyzajtakipserver.exception.BadRequestException;
import com.peyzaj.peyzajtakipserver.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final LoginAttemptLimiter loginAttemptLimiter;

    @PostMapping("/login")
    public AuthResponseDto login(@Valid @RequestBody LoginRequestDto loginRequestDto, HttpServletRequest request) {
        String key = LoginAttemptLimiter.key(loginRequestDto.getEmail(), request.getRemoteAddr());
        loginAttemptLimiter.check(key);
        try {
            AuthResponseDto response = authService.login(loginRequestDto);
            loginAttemptLimiter.succeeded(key);
            return response;
        } catch (BadRequestException e) {
            loginAttemptLimiter.failed(key);
            throw e;
        }
    }
}
