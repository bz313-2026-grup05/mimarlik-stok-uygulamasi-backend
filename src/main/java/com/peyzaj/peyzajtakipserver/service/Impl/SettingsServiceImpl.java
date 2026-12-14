package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.StockDefaultsResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockDefaultsUpdateDto;
import com.peyzaj.peyzajtakipserver.Dtos.UserSettingsResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.UserSettingsUpdateDto;
import com.peyzaj.peyzajtakipserver.entity.AppSettingsEntity;
import com.peyzaj.peyzajtakipserver.entity.User;
import com.peyzaj.peyzajtakipserver.exception.ResourceNotFoundException;
import com.peyzaj.peyzajtakipserver.repository.AppSettingsRepository;
import com.peyzaj.peyzajtakipserver.repository.UserRepository;
import com.peyzaj.peyzajtakipserver.service.SettingsService;
import com.peyzaj.peyzajtakipserver.util.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SettingsServiceImpl implements SettingsService {

    private final UserRepository userRepository;
    private final AppSettingsRepository appSettingsRepository;

    @Override
    public UserSettingsResponseDto getMySettings() {
        return toDto(findCurrentUser());
    }

    @Override
    @Transactional
    public UserSettingsResponseDto updateMySettings(UserSettingsUpdateDto request) {
        User user = findCurrentUser();
        if (request.getDarkThemeEnabled() != null) {
            user.setDarkThemeEnabled(request.getDarkThemeEnabled());
        }
        if (request.getFontSize() != null) {
            user.setFontSize(request.getFontSize());
        }
        if (request.getCriticalStockBadgeEnabled() != null) {
            user.setCriticalStockBadgeEnabled(request.getCriticalStockBadgeEnabled());
        }
        return toDto(user);
    }

    @Override
    @Transactional
    public StockDefaultsResponseDto getStockDefaults() {
        return toDto(findOrCreateAppSettings());
    }

    @Override
    @Transactional
    public StockDefaultsResponseDto updateStockDefaults(StockDefaultsUpdateDto request) {
        AppSettingsEntity settings = findOrCreateAppSettings();
        settings.setDefaultMinStockLevel(request.getDefaultMinStockLevel());
        return toDto(appSettingsRepository.save(settings));
    }

    private User findCurrentUser() {
        return userRepository.findById(CurrentUser.requireId())
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));
    }

    private AppSettingsEntity findOrCreateAppSettings() {
        return appSettingsRepository.findAll().stream().findFirst()
                .orElseGet(() -> appSettingsRepository.save(new AppSettingsEntity()));
    }

    private static UserSettingsResponseDto toDto(User user) {
        return UserSettingsResponseDto.builder()
                .darkThemeEnabled(Boolean.TRUE.equals(user.getDarkThemeEnabled()))
                .fontSize(user.getFontSize())
                .criticalStockBadgeEnabled(Boolean.TRUE.equals(user.getCriticalStockBadgeEnabled()))
                .build();
    }

    private static StockDefaultsResponseDto toDto(AppSettingsEntity settings) {
        return StockDefaultsResponseDto.builder()
                .defaultMinStockLevel(settings.getDefaultMinStockLevel())
                .build();
    }
}
