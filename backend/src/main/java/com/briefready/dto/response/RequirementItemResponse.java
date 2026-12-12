package com.briefready.dto.response;

import com.briefready.enums.Category;
import com.briefready.enums.ItemStatus;

public record RequirementItemResponse(
        Long id,
        Category category,
        String label,
        ItemStatus status,
        String detail,
        String sourceQuote,
        Integer startIndex,
        Integer endIndex
) {
}
