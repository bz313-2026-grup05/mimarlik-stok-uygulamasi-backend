package com.peyzaj.peyzajtakipserver.Dtos;

import com.peyzaj.peyzajtakipserver.enums.Role;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/** Giriş ekranından gelen istek. role alanı opsiyoneldir; gönderilirse kullanıcının rolüyle eşleşmesi doğrulanır. */
@Getter
@Setter
public class LoginRequestDto {

    @NotBlank(message = "E-posta adresi zorunludur.")
    private String email;

    @NotBlank(message = "Şifre zorunludur.")
    private String password;

    private Role role;

    /** true ise uzun ömürlü (kalıcı) token üretilir; gönderilmezse false kabul edilir. */
    private boolean rememberMe;
}
