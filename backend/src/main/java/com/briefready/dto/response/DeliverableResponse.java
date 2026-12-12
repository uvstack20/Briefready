package com.briefready.dto.response;

import com.briefready.enums.DeliverableSource;

public record DeliverableResponse(
        Long id,
        String text,
        String sourceQuote,
        DeliverableSource source,
        boolean complete
) {
}
