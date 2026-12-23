package com.peyzaj.peyzajtakipserver.entity;

import com.peyzaj.peyzajtakipserver.enums.PeriodUnit;
import com.peyzaj.peyzajtakipserver.enums.ProjectPeriod;
import com.peyzaj.peyzajtakipserver.enums.ProjectStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "projects")
public class ProjectEntity extends BaseEntity {

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "address", length = 500)
    private String address;

    @Column(name = "scheduled_date_time", nullable = false)
    private LocalDateTime scheduledDateTime;

    @Column(name = "completed_date_time")
    private LocalDateTime completedDateTime;

    @Column(name = "last_completed_date_time")
    private LocalDateTime lastCompletedDateTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ProjectStatus status = ProjectStatus.PLANNED;

    @Enumerated(EnumType.STRING)
    @Column(name = "period", nullable = false, length = 20)
    private ProjectPeriod period = ProjectPeriod.NONE;

    // Yalnızca period = CUSTOM iken doludur (ör. 10 + DAY = 10 günde bir)
    @Column(name = "period_interval")
    private Integer periodInterval;

    @Enumerated(EnumType.STRING)
    @Column(name = "period_unit", length = 10)
    private PeriodUnit periodUnit;

    @Column(name = "period_end_date")
    private LocalDate periodEndDate;

    // Tamamlanınca oluşturulan sonraki periyodik bakım; tekrar tamamlanırsa ikincisi oluşmasın diye tutulur
    @Column(name = "next_project_id")
    private Long nextProjectId;

    // "Bakım gecikti" bildirimi bir kez gönderilir
    @Column(name = "overdue_notified_at")
    private LocalDateTime overdueNotifiedAt;

    @Column(name = "parent_project_id")
    private Long parentProjectId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assigned_user_id", nullable = false)
    private User assignedUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private ProductEntity product;
}
