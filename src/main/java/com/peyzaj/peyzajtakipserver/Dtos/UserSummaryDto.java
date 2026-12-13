package com.peyzaj.peyzajtakipserver.Dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class UserSummaryDto {
    private long totalCount;
    private long adminCount;
    private long staffCount;
}
