package com.peyzaj.peyzajtakipserver.Dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ProjectSummaryDto {
    private long todayCount;
    private long weekCount;
}
