package com.briefready.analysis;

import com.briefready.dto.response.BriefFieldResponse;
import com.briefready.enums.Category;
import com.briefready.enums.ItemStatus;

import java.util.List;

public final class AnalysisModels {

    private AnalysisModels() {
    }

    public record SentenceSpan(String text, int startIndex, int endIndex) {
    }

    public record AnalyzedItem(
            Category category,
            String label,
            ItemStatus status,
            String detail,
            String sourceQuote,
            Integer startIndex,
            Integer endIndex
    ) {
    }

    public record AnalyzedVagueTerm(
            String term,
            String quote,
            int startIndex,
            int endIndex,
            String whyItMatters,
            Category category,
            String suggestedQuestion
    ) {
    }

    public record AnalyzedDeliverable(
            String text,
            String sourceQuote
    ) {
    }

    public record AnalyzedQuestion(
            int priority,
            Category category,
            String text
    ) {
    }

    public record ComposedBrief(
            String content,
            List<BriefFieldResponse> fields
    ) {
    }

    public record AnalysisResult(
            String analyzerVersion,
            String derivedProjectName,
            String originalRequest,
            List<AnalyzedItem> items,
            List<AnalyzedVagueTerm> vagueTerms,
            ComposedBrief brief,
            List<AnalyzedDeliverable> deliverables,
            List<AnalyzedQuestion> questions
    ) {
    }
}
