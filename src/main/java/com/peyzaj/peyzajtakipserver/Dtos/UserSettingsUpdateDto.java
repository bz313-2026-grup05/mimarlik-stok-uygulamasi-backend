package com.peyzaj.peyzajtakipserver.Dtos;

import com.peyzaj.peyzajtakipserver.enums.FontSize;
import lombok.Getter;
import lombok.Setter;

/** Ayarlar ekranındaki her kontrol kendi değerini anlık gönderir; gönderilmeyen alanlar değiştirilmez. */
@Getter
@Setter
public class UserSettingsUpdateDto {
    private Boolean darkThemeEnabled;
    private FontSize fontSize;
    private Boolean criticalStockBadgeEnabled;
}
