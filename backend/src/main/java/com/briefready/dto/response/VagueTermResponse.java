package com.briefready.dto.response;

public record VagueTermResponse(
        String term,
        String quote,
        int startIndex,
        int endIndex,
        String whyItMatters
) {
}
