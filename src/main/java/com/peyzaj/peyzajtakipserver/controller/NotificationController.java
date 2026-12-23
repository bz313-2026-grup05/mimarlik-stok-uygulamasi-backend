package com.peyzaj.peyzajtakipserver.controller;

import com.peyzaj.peyzajtakipserver.Dtos.NotificationDto;
import com.peyzaj.peyzajtakipserver.service.NotificationService;
import com.peyzaj.peyzajtakipserver.util.CurrentUser;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    /** Oturum açmış kullanıcının görev/bakım bildirimleri (kritik stok için /api/stock-notifications). limit: son N kayıt ve tüm okunmamışlar. */
    @GetMapping
    public List<NotificationDto> list(@RequestParam(required = false) @Positive @Max(100) Integer limit) {
        return notificationService.getGeneralByUserId(CurrentUser.requireId(), limit);
    }

    /** Görüntülenen bildirimleri okundu yapar (stok bildirimleri dahil). PATCH /api/notifications/read?ids=1,2 */
    @PatchMapping("/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAsRead(@RequestParam List<Long> ids) {
        notificationService.markOwnedAsRead(ids, CurrentUser.requireId());
    }
}
