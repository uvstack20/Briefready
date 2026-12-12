package com.briefready.analysis.extractors;

import com.briefready.analysis.AnalysisModels.AnalyzedItem;
import com.briefready.analysis.QuoteLocator;
import com.briefready.analysis.QuoteLocator.Span;
import com.briefready.enums.Category;
import com.briefready.enums.ItemStatus;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ResponsibilityExtractor {

    private static final Pattern CONFIRMED_CONTENT = Pattern.compile(
            "\\b(?:" +
                    "(?:we|client|our\\s+team|i)\\s+(?:will|'ll)\\s+(?:provide|supply|send|share|give)\\s+(?:all\\s+|the\\s+|our\\s+)?(?:text|copy|content|photos?|images?|videos?|assets?)(?:\\s*(?:,|and)\\s*(?:text|copy|content|photos?|images?|videos?|assets?|logos?))*" +
                    "|(?:text|copy|content|photos?|images?)\\s+(?:will\\s+be\\s+)?(?:provided|supplied)\\s+by\\s+(?:us|the\\s+client|our\\s+team)" +
                    "|(?:you|developer|freelancer|agency)\\s+(?:will|'ll)\\s+(?:write|create|produce|provide)\\s+(?:all\\s+|the\\s+)?(?:copy|text|content)" +
                    "|copywriting\\s+included" +
                    ")\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern UNCLEAR_CONTENT = Pattern.compile(
            "\\b(?:content|copy|photos?|images?)\\s+(?:tbd|to\\s+be\\s+decided|maybe|not\\s+ready)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern CONFIRMED_RESPONSIBILITY = Pattern.compile(
            "\\b(?:" +
                    "(?:our\\s+team|we|the\\s+client|client|you|your\\s+team|developer|freelancer)\\s+(?:will|'ll)\\s+(?:handle|manage|build|design|develop|deploy|host|maintain|test|provide|supply|write|review|approve)[^.!?\n;]{0,50}" +
                    "|responsible\\s+for\\s+[^.!?\n;]{3,50}" +
                    ")",
            Pattern.CASE_INSENSITIVE
    );

    private final QuoteLocator quoteLocator;

    public ResponsibilityExtractor(QuoteLocator quoteLocator) {
        this.quoteLocator = quoteLocator;
    }

    public Optional<AnalyzedItem> extractContentOwnership(String original) {
        Matcher confirmed = CONFIRMED_CONTENT.matcher(original);
        if (confirmed.find()) {
            Span span = quoteLocator.clipSpan(original, confirmed.start(), confirmed.end());
            return Optional.of(new AnalyzedItem(
                    Category.CONTENT_OWNERSHIP,
                    Category.CONTENT_OWNERSHIP.getDefaultLabel(),
                    ItemStatus.CONFIRMED,
                    "Content ownership explicitly stated: \"" + span.quote() + "\".",
                    span.quote(),
                    span.startIndex(),
                    span.endIndex()
            ));
        }

        Matcher unclear = UNCLEAR_CONTENT.matcher(original);
        if (unclear.find()) {
            Span span = quoteLocator.clipSpan(original, unclear.start(), unclear.end());
            return Optional.of(new AnalyzedItem(
                    Category.CONTENT_OWNERSHIP,
                    Category.CONTENT_OWNERSHIP.getDefaultLabel(),
                    ItemStatus.UNCLEAR,
                    "\"" + span.quote() + "\" does not confirm who owns text and media delivery.",
                    span.quote(),
                    span.startIndex(),
                    span.endIndex()
            ));
        }

        return Optional.empty();
    }

    public Optional<AnalyzedItem> extractResponsibilities(String original) {
        Matcher confirmed = CONFIRMED_RESPONSIBILITY.matcher(original);
        if (confirmed.find()) {
            Span span = quoteLocator.clipSpan(original, confirmed.start(), confirmed.end());
            return Optional.of(new AnalyzedItem(
                    Category.RESPONSIBILITIES,
                    Category.RESPONSIBILITIES.getDefaultLabel(),
                    ItemStatus.CONFIRMED,
                    "Role responsibility explicitly stated: \"" + span.quote() + "\".",
                    span.quote(),
                    span.startIndex(),
                    span.endIndex()
            ));
        }
        return Optional.empty();
    }
}
