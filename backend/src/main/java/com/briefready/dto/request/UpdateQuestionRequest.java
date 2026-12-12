package com.briefready.dto.request;

import com.briefready.enums.QuestionStatus;
import jakarta.validation.constraints.Size;

public record UpdateQuestionRequest(
        @Size(max = 5000, message = "Answer must not exceed 5000 characters")
        String answer,
        QuestionStatus status
) {
}
