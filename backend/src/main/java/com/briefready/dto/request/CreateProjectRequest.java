package com.briefready.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateProjectRequest(
        @Size(max = 200, message = "projectName must not exceed 200 characters")
        String projectName,

        @NotBlank(message = "originalRequest is required")
        @Size(min = 10, max = 20000, message = "originalRequest must be between 10 and 20000 characters")
        String originalRequest
) {
}
