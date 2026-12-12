package com.briefready.dto.request;

import com.briefready.dto.response.BriefFieldResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UpdateBriefRequest(
        @NotBlank(message = "Brief content is required")
        @Size(max = 100000, message = "Brief content is too long")
        String content,

        @NotNull(message = "Brief fields are required")
        List<@Valid BriefFieldResponse> fields
) {
}
