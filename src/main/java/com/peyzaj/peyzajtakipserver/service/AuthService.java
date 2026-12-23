package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.Dtos.AuthResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.LoginRequestDto;

public interface AuthService {
    AuthResponseDto login(LoginRequestDto loginRequestDto);
}
