package com.peyzaj.peyzajtakipserver.Dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Yönetici tarafından çalışan şifresi güncelleme isteği. */
@Getter
@Setter
public class UserPasswordUpdateDto {

    @NotBlank(message = "Yeni şifre zorunludur.")
    @Size(min = 8, max = 64, message = "Şifre 8 ile 64 karakter arasında olmalıdır.")
    private String password;
}
