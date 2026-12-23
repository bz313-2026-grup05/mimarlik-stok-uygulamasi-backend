package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.Dtos.NotificationDto;
import com.peyzaj.peyzajtakipserver.entity.AppSettingsEntity;
import com.peyzaj.peyzajtakipserver.entity.User;
import com.peyzaj.peyzajtakipserver.enums.NotificationType;
import com.peyzaj.peyzajtakipserver.enums.Role;
import com.peyzaj.peyzajtakipserver.enums.StockMovementType;
import com.peyzaj.peyzajtakipserver.repository.AppSettingsRepository;
import com.peyzaj.peyzajtakipserver.repository.StockMovementRepository;
import com.peyzaj.peyzajtakipserver.repository.StockMovementRepository.UserProductTotal;
import com.peyzaj.peyzajtakipserver.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Gün sonunda yöneticilere, stoğa kimin ne kadar ekleyip çıkardığını bildirim olarak gönderir. */
@Service
public class StockReportService {

    private static final int MESSAGE_MAX_LENGTH = 4000;
    private static final int RESERVED_FOR_FOOTER = 60;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final StockMovementRepository movementRepository;
    private final UserRepository userRepository;
    private final AppSettingsRepository appSettingsRepository;
    private final NotificationService notificationService;
    private final LocalTime reportTime;

    public StockReportService(StockMovementRepository movementRepository, UserRepository userRepository,
                              AppSettingsRepository appSettingsRepository, NotificationService notificationService,
                              @Value("${app.stock-report-time}") String reportTime) {
        this.movementRepository = movementRepository;
        this.userRepository = userRepository;
        this.appSettingsRepository = appSettingsRepository;
        this.notificationService = notificationService;
        this.reportTime = LocalTime.parse(reportTime);
    }

    /** Sık denetlenir: sunucu rapor saatinde kapalıysa rapor açılınca gönderilir. */
    @Scheduled(initialDelay = 90_000, fixedDelay = 300_000)
    @Transactional
    public void sendDueReport() {
        sendDueReport(LocalDateTime.now());
    }

    /**
     * Rapor, bir önceki raporun bittiği andan rapor saatine kadar olan hareketleri kapsar; böylece hiçbir hareket
     * atlanmaz veya iki kez raporlanmaz. Hareket yoksa bildirim gönderilmez.
     */
    @Transactional
    public void sendDueReport(LocalDateTime now) {
        // Bir dakika beklenir: rapor saatinden hemen önce başlayan işlemler tamamlanmış olur.
        LocalDateTime reference = now.minusMinutes(1);
        LocalDateTime end = reference.toLocalDate().atTime(reportTime);
        if (end.isAfter(reference)) {
            end = end.minusDays(1);
        }
        AppSettingsEntity settings = appSettingsRepository.findAll().stream().findFirst()
                .orElseGet(() -> appSettingsRepository.save(new AppSettingsEntity()));
        LocalDateTime last = settings.getLastStockReportAt();
        if (last != null && !last.isBefore(end)) {
            return;
        }
        LocalDateTime start = last == null ? end.minusDays(1) : last;
        settings.setLastStockReportAt(end);

        List<UserProductTotal> totals = movementRepository.sumByUserAndProduct(start, end, StockMovementType.OUT);
        if (totals.isEmpty()) {
            return;
        }
        String title = "Gün sonu stok raporu - " + end.format(DATE);
        String message = buildMessage(start, end, totals);
        for (User admin : userRepository.findAllByRoleAndIsActiveTrue(Role.ADMIN)) {
            notificationService.create(NotificationDto.builder()
                    .userId(admin.getId()).title(title).message(message).type(NotificationType.GENERAL).build());
        }
    }

    private String buildMessage(LocalDateTime start, LocalDateTime end, List<UserProductTotal> totals) {
        Map<Long, List<UserProductTotal>> byUser = totals.stream()
                .collect(Collectors.groupingBy(UserProductTotal::getUserId, LinkedHashMap::new, Collectors.toList()));
        Map<Long, String> names = userRepository.findAllById(byUser.keySet()).stream()
                .collect(Collectors.toMap(User::getId, User::getFullName));

        StringBuilder message = new StringBuilder(start.format(DATE_TIME)).append(" - ").append(end.format(DATE_TIME))
                .append("\nToplam: ").append(summary(totals));
        int skipped = 0;
        for (Map.Entry<Long, List<UserProductTotal>> entry : byUser.entrySet()) {
            String head = "\n\n" + names.getOrDefault(entry.getKey(), "Silinmiş kullanıcı")
                    + ": " + summary(entry.getValue());
            String detail = entry.getValue().stream()
                    .map(t -> "\n• " + t.getProductName() + ": " + summary(List.of(t))).collect(Collectors.joining());
            int room = MESSAGE_MAX_LENGTH - RESERVED_FOR_FOOTER - message.length();
            // Sığmazsa önce ürün ayrıntısı, sonra kişi satırı bırakılır; toplam her zaman doğrudur.
            if (head.length() + detail.length() <= room) {
                message.append(head).append(detail);
            } else if (head.length() <= room) {
                message.append(head);
            } else {
                skipped++;
            }
        }
        if (skipped > 0) {
            message.append("\n\n").append(skipped).append(" kişi daha işlem yaptı.");
        }
        return message.toString();
    }

    private static String summary(List<UserProductTotal> totals) {
        BigDecimal added = sum(totals, UserProductTotal::getAdded);
        BigDecimal removed = sum(totals, UserProductTotal::getRemoved);
        if (removed.signum() == 0) {
            return plain(added) + " eklendi";
        }
        return added.signum() == 0 ? plain(removed) + " çıkarıldı"
                : plain(added) + " eklendi, " + plain(removed) + " çıkarıldı";
    }

    private static BigDecimal sum(List<UserProductTotal> totals, Function<UserProductTotal, BigDecimal> field) {
        return totals.stream().map(field).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String plain(BigDecimal value) {
        return value.signum() == 0 ? "0" : value.stripTrailingZeros().toPlainString();
    }
}
