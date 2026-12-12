package com.briefready.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnalyzeRequest(
        @NotBlank(message = "originalRequest is required")
        @Size(min = 10, max = 20000, message = "originalRequest must be between 10 and 20000 characters")
        String originalRequest
) {
}
