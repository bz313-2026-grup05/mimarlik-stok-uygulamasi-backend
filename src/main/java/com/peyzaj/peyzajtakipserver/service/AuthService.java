package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.Dtos.AuthResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.LoginRequestDto;
import com.peyzaj.peyzajtakipserver.Dtos.RegisterRequestDto;

public interface AuthService {
    AuthResponseDto login(LoginRequestDto loginRequestDto);

    AuthResponseDto register(RegisterRequestDto registerRequestDto);
}
