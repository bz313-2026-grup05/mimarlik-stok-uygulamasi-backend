package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.Dtos.StockDefaultsResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockDefaultsUpdateDto;
import com.peyzaj.peyzajtakipserver.Dtos.UserSettingsResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.UserSettingsUpdateDto;

public interface SettingsService {
    UserSettingsResponseDto getMySettings();
    UserSettingsResponseDto updateMySettings(UserSettingsUpdateDto request);
    StockDefaultsResponseDto getStockDefaults();
    StockDefaultsResponseDto updateStockDefaults(StockDefaultsUpdateDto request);
}
