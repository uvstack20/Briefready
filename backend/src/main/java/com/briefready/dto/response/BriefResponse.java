package com.briefready.dto.response;

import java.time.Instant;
import java.util.List;

public record BriefResponse(
        int version,
        boolean editedByUser,
        String content,
        List<BriefFieldResponse> fields,
        Instant createdAt
) {
}
