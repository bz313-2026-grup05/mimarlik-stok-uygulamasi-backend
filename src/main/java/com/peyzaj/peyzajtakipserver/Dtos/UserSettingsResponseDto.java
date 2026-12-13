package com.peyzaj.peyzajtakipserver.Dtos;

import com.peyzaj.peyzajtakipserver.enums.FontSize;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserSettingsResponseDto {
    private Boolean darkThemeEnabled;
    private FontSize fontSize;
    private Boolean criticalStockBadgeEnabled;
}
