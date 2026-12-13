package com.peyzaj.peyzajtakipserver.Dtos;

import com.peyzaj.peyzajtakipserver.enums.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** Giriş ekranından gelen istek. role alanı, "Admin olarak giriş yap" / "Calisan olarak giriş yap" butonlarından hangisine basıldığını taşır. */
@Getter
@Setter
public class LoginRequestDto {

    @NotBlank(message = "Kullanıcı adı zorunludur.")
    private String email;

    @NotBlank(message = "Şifre zorunludur.")
    private String password;

    @NotNull(message = "Giriş rolü zorunludur.")
    private Role role;
}
