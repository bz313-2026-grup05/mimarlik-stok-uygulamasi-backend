package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.AuthResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.LoginRequestDto;
import com.peyzaj.peyzajtakipserver.Dtos.RegisterRequestDto;
import com.peyzaj.peyzajtakipserver.service.AuthService;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    @Override
    public AuthResponseDto login(LoginRequestDto loginRequestDto) {
        // ...
        return null;
    }

    @Override
    public AuthResponseDto register(RegisterRequestDto registerRequestDto) {
        // ...
        return null;
    }
}
