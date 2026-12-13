package com.peyzaj.peyzajtakipserver.Dtos;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AuthResponseDto {
    private String token;
    private UserDto user;
}
