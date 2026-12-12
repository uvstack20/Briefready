package com.briefready.dto.request;

import jakarta.validation.constraints.Size;

public record UpdateDeliverableRequest(
        @Size(min = 1, max = 500, message = "Deliverable text must be between 1 and 500 characters")
        String text,
        Boolean complete
) {
}
