package com.briefready.dto.response;

public record SummaryCountsResponse(
        int confirmed,
        int unclear,
        int missing
) {
}
