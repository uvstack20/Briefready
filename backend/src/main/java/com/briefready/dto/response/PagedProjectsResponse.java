package com.briefready.dto.response;

import java.util.List;

public record PagedProjectsResponse(
        List<ProjectSummaryResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) {
}
