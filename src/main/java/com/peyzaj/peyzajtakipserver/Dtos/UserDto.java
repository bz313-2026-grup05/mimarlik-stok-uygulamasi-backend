package com.peyzaj.peyzajtakipserver.Dtos;

import com.peyzaj.peyzajtakipserver.enums.Role;
import lombok.Builder;
import lombok.Getter;

/** Kullanıcı yanıt modeli; parola bilgisi içermez. */
@Getter
@Builder
public class UserDto {
    private Long id;
    private String fullName;
    private String email;
    private Role role;
    private Boolean isActive;
}
