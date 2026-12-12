package com.briefready.analysis.extractors;

import com.briefready.analysis.AnalysisModels.AnalyzedItem;
import com.briefready.analysis.QuoteLocator;
import com.briefready.analysis.QuoteLocator.Span;
import com.briefready.enums.Category;
import com.briefready.enums.ItemStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ConstraintExtractor {

    private static final Pattern NEGATED_FEATURE = Pattern.compile(
            "\\b(?:no|without|never|skip|exclude|excluding|avoid|doesn't\\s+need|does\\s+not\\s+need|don't\\s+need|do\\s+not\\s+need|no\\s+need\\s+for)\\s+(?:a\\s+|an\\s+|any\\s+|the\\s+)?(?:user\\s+login|login|authentication|payments?|payment\\s+gateway|blog|backend|database|cms|e-?commerce|shopping\\s+cart|cart|sign[- ]?up|user\\s+accounts?|accounts?)(?:\\s+(?:needed|required))?\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern LANGUAGE_CONSTRAINT = Pattern.compile(
            "\\b(?:(?:must\\s+be\\s+in|available\\s+in|support(?:s|ing)?|in)\\s+(?:Hindi|English|Spanish|French|German|Arabic|Tamil|Marathi|Bengali|Gujarati)(?:\\s*(?:and|,)\\s*(?:Hindi|English|Spanish|French|German|Arabic|Tamil|Marathi|Bengali|Gujarati))+|bilingual|multi[- ]?lingual)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern TECHNICAL_CONSTRAINT = Pattern.compile(
            "\\b(?:must\\s+work\\s+on\\s+mobile|works?\\s+on\\s+mobile|mobile[- ]?first|mobile[- ]?responsive|responsive\\s+design|WCAG(?:\\s+2\\.[01])?\\s*(?:AA|AAA)?|GDPR\\s+compliant|HIPAA|offline\\s+(?:mode|support)|SEO[- ]friendly)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final QuoteLocator quoteLocator;

    public ConstraintExtractor(QuoteLocator quoteLocator) {
        this.quoteLocator = quoteLocator;
    }

    public List<AnalyzedItem> extract(String original) {
        List<AnalyzedItem> items = new ArrayList<>();
        List<int[]> occupied = new ArrayList<>();

        collectMatches(original, NEGATED_FEATURE, "Explicit exclusion / non-requirement constraint: \"{quote}\".", items, occupied);
        collectMatches(original, LANGUAGE_CONSTRAINT, "Language constraint stated: \"{quote}\".", items, occupied);
        collectMatches(original, TECHNICAL_CONSTRAINT, "Technical or platform constraint stated: \"{quote}\".", items, occupied);

        return items;
    }

    private void collectMatches(
            String original,
            Pattern pattern,
            String detailTemplate,
            List<AnalyzedItem> items,
            List<int[]> occupied
    ) {
        Matcher matcher = pattern.matcher(original);
        while (matcher.find()) {
            int start = matcher.start();
            int end = matcher.end();
            if (overlaps(occupied, start, end)) {
                continue;
            }
            occupied.add(new int[]{start, end});
            Span span = quoteLocator.clipSpan(original, start, end);
            items.add(new AnalyzedItem(
                    Category.CONSTRAINTS,
                    Category.CONSTRAINTS.getDefaultLabel(),
                    ItemStatus.CONFIRMED,
                    detailTemplate.replace("{quote}", span.quote()),
                    span.quote(),
                    span.startIndex(),
                    span.endIndex()
            ));
        }
    }

    private boolean overlaps(List<int[]> ranges, int start, int end) {
        for (int[] range : ranges) {
            if (start < range[1] && end > range[0]) {
                return true;
            }
        }
        return false;
    }
}
