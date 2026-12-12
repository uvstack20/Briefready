package com.briefready.analysis.extractors;

import com.briefready.analysis.AnalysisModels.AnalyzedItem;
import com.briefready.analysis.QuoteLocator;
import com.briefready.analysis.QuoteLocator.Span;
import com.briefready.enums.Category;
import com.briefready.enums.ItemStatus;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ExtractorSupport {

    private static final Pattern NEGATION_PREFIX = Pattern.compile(
            "(?i)\\b(?:no|not|without|never|skip|exclude|excluding|avoid|don't\\s+need|do\\s+not\\s+need|doesn't\\s+need|does\\s+not\\s+need|no\\s+need\\s+for)\\s+(?:a\\s+|an\\s+|any\\s+|the\\s+)?$"
    );

    private ExtractorSupport() {
    }

    public static boolean isNegated(String original, int matchStart) {
        int lookbackStart = Math.max(0, matchStart - 45);
        String prefix = original.substring(lookbackStart, matchStart);
        int sentenceBreak = Math.max(
                Math.max(prefix.lastIndexOf('.'), prefix.lastIndexOf('\n')),
                Math.max(prefix.lastIndexOf(';'), prefix.lastIndexOf('!'))
        );
        if (sentenceBreak >= 0) {
            prefix = prefix.substring(sentenceBreak + 1);
        }
        return NEGATION_PREFIX.matcher(prefix).find();
    }

    public static Optional<AnalyzedItem> findFirstNonNegated(
            String original,
            Pattern pattern,
            Category category,
            ItemStatus status,
            String detailTemplate,
            QuoteLocator quoteLocator
    ) {
        Matcher matcher = pattern.matcher(original);
        while (matcher.find()) {
            if (isNegated(original, matcher.start())) {
                continue;
            }
            Span span = quoteLocator.clipSpan(original, matcher.start(), matcher.end());
            String detail = detailTemplate.replace("{quote}", span.quote());
            return Optional.of(new AnalyzedItem(
                    category,
                    category.getDefaultLabel(),
                    status,
                    detail,
                    span.quote(),
                    span.startIndex(),
                    span.endIndex()
            ));
        }
        return Optional.empty();
    }
}
