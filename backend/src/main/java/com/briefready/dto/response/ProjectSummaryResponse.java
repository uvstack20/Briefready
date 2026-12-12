package com.briefready.dto.response;

import com.briefready.enums.ProjectStatus;
import java.time.Instant;

public record ProjectSummaryResponse(
        Long id,
        String projectName,
        ProjectStatus status,
        SummaryCountsResponse summary,
        Instant createdAt,
        Instant updatedAt
) {
}
