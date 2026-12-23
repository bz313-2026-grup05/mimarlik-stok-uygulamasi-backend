package com.peyzaj.peyzajtakipserver.Dtos;

import com.peyzaj.peyzajtakipserver.enums.PeriodUnit;
import com.peyzaj.peyzajtakipserver.enums.ProjectPeriod;
import com.peyzaj.peyzajtakipserver.enums.ProjectStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class ProjectDto {
    private Long id;
    private String name;
    private String description;
    private String address;
    private LocalDateTime scheduledDateTime;
    private LocalDateTime completedDateTime;
    private LocalDateTime lastCompletedDateTime;
    private ProjectStatus status;
    private ProjectPeriod period;
    private Integer periodInterval;
    private PeriodUnit periodUnit;
    private LocalDate periodEndDate;
    private Long parentProjectId;
    private Long assignedUserId;
    private String assignedUserEmail;
    private String assignedUserFullName;
    private Long productId;
    private String productName;
}
