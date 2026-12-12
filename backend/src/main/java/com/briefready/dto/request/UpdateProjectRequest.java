package com.briefready.dto.request;

import com.briefready.enums.ProjectStatus;
import jakarta.validation.constraints.Size;

public record UpdateProjectRequest(
        @Size(min = 1, max = 200, message = "projectName must be between 1 and 200 characters")
        String projectName,
        ProjectStatus status
) {
}
