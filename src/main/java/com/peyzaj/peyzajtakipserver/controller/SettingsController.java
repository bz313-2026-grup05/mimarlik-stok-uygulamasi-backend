package com.peyzaj.peyzajtakipserver.controller;

import com.peyzaj.peyzajtakipserver.Dtos.StockDefaultsResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockDefaultsUpdateDto;
import com.peyzaj.peyzajtakipserver.Dtos.UserDto;
import com.peyzaj.peyzajtakipserver.Dtos.UserSettingsResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.UserSettingsUpdateDto;
import com.peyzaj.peyzajtakipserver.service.SecurityService;
import com.peyzaj.peyzajtakipserver.service.SettingsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final SettingsService settingsService;
    private final SecurityService securityService;

    public SettingsController(SettingsService settingsService, SecurityService securityService) {
        this.settingsService = settingsService;
        this.securityService = securityService;
    }

    /** Ayarlar ekranındaki "Hesap" kartı: giriş yapmış kullanıcının bilgisi. */
    @GetMapping("/account")
    public UserDto getAccount() {
        return securityService.getLoggedInUser();
    }

    @GetMapping("/me")
    public UserSettingsResponseDto getMySettings() {
        return settingsService.getMySettings();
    }

    @PatchMapping("/me")
    public UserSettingsResponseDto updateMySettings(@Valid @RequestBody UserSettingsUpdateDto request) {
        return settingsService.updateMySettings(request);
    }

    /** Ayarlar ekranındaki "Stok" kartı: sadece Admin görür/değiştirir. */
    @GetMapping("/stock-defaults")
    @PreAuthorize("hasRole('ADMIN')")
    public StockDefaultsResponseDto getStockDefaults() {
        return settingsService.getStockDefaults();
    }

    @PatchMapping("/stock-defaults")
    @PreAuthorize("hasRole('ADMIN')")
    public StockDefaultsResponseDto updateStockDefaults(@Valid @RequestBody StockDefaultsUpdateDto request) {
        return settingsService.updateStockDefaults(request);
    }
}
