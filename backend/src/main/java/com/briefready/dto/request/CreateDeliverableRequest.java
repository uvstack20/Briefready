package com.briefready.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDeliverableRequest(
        @NotBlank(message = "Deliverable text is required")
        @Size(max = 500, message = "Deliverable text must not exceed 500 characters")
        String text
) {
}
