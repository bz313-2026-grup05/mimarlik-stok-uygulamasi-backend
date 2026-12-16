package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.AuthResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.LoginRequestDto;
import com.peyzaj.peyzajtakipserver.Dtos.RegisterRequestDto;
import com.peyzaj.peyzajtakipserver.Security.JwtService;
import com.peyzaj.peyzajtakipserver.converter.UserConverter;
import com.peyzaj.peyzajtakipserver.entity.User;
import com.peyzaj.peyzajtakipserver.exception.BadRequestException;
import com.peyzaj.peyzajtakipserver.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserConverter userConverter;

    @Value("${jwt.remember-me-expiration-ms}")
    private long rememberMeExpirationMs;

    @Override
    public AuthResponseDto login(LoginRequestDto loginRequestDto) {
        Authentication authentication;
        try {
            String email = loginRequestDto.getEmail() == null ? "" : loginRequestDto.getEmail().trim();
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, loginRequestDto.getPassword())
            );
        } catch (BadCredentialsException e) {
            throw new BadRequestException("Kullanıcı adı veya şifre hatalı.");
        }

        User user = (User) authentication.getPrincipal();

        if (loginRequestDto.getRole() != null && user.getRole() != loginRequestDto.getRole()) {
            throw new BadRequestException("Bu hesap seçilen rolle giriş yapamaz.");
        }

        String token = loginRequestDto.isRememberMe()
                ? jwtService.generateToken(user, rememberMeExpirationMs)
                : jwtService.generateToken(user);
        return AuthResponseDto.builder()
                .token(token)
                .user(userConverter.toDto(user))
                .build();
    }

    @Override
    public AuthResponseDto register(RegisterRequestDto registerRequestDto) {
        // Giriş ekranı kapsamı dışında; dokunulmadı.
        return null;
    }
}
