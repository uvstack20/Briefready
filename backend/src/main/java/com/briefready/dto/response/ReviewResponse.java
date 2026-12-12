package com.briefready.dto.response;

import com.briefready.enums.ProjectStatus;
import java.time.Instant;
import java.util.List;

public record ReviewResponse(
        Long projectId,
        String projectName,
        ProjectStatus status,
        String originalRequest,
        Instant analyzedAt,
        SummaryCountsResponse summary,
        List<RequirementItemResponse> items,
        List<VagueTermResponse> vagueTerms,
        BriefResponse brief,
        List<DeliverableResponse> deliverables,
        List<ClientQuestionResponse> questions
) {
}
