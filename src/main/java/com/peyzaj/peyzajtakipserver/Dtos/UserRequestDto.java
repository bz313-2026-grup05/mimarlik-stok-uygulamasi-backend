package com.peyzaj.peyzajtakipserver.Dtos;

import com.peyzaj.peyzajtakipserver.enums.Role;
import lombok.Getter;
import lombok.Setter;

/** Kullanıcı oluşturma ve güncelleme isteği. Parola hiçbir yanıt DTO'suna yazılmaz. */
@Getter
@Setter
public class UserRequestDto {
    private String fullName;
    private String email;
    private String password;
    private Role role;
}
