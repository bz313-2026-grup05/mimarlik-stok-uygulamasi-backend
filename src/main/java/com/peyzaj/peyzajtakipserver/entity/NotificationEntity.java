package com.peyzaj.peyzajtakipserver.entity;

import com.peyzaj.peyzajtakipserver.enums.NotificationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "notifications")
public class NotificationEntity extends BaseEntity {


    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "message", nullable = false, length = 4000)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private NotificationType type;


    @Column(name = "is_read", nullable = false)
    private Boolean isRead = false;


    @Column(name = "read_date_time")
    private LocalDateTime readDateTime;


    @Column(name = "product_type_id")
    private Long productId;

    // Bakım/proje bildirimleri (MAINTENANCE_TIME) için ilgili proje kaydı
    @Column(name = "project_id")
    private Long projectId;
}
