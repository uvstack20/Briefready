package com.briefready.dto.response;

import com.briefready.enums.Category;
import com.briefready.enums.QuestionStatus;

public record ClientQuestionResponse(
        Long id,
        int priority,
        Category category,
        String text,
        String answer,
        QuestionStatus status
) {
}
