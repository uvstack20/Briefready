package com.briefready.dto.response;

import com.briefready.enums.BriefFieldStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BriefFieldResponse(
        @NotBlank @Size(max = 60) String key,
        @NotBlank @Size(max = 100) String label,
        @NotNull @Size(max = 10000) String value,
        @NotNull BriefFieldStatus status
) {
}
