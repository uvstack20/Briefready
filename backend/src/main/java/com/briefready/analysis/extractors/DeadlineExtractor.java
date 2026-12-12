package com.briefready.analysis.extractors;

import com.briefready.analysis.AnalysisModels.AnalyzedItem;
import com.briefready.analysis.QuoteLocator;
import com.briefready.analysis.QuoteLocator.Span;
import com.briefready.enums.Category;
import com.briefready.enums.ItemStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class DeadlineExtractor {

    private static final String MONTHS =
            "(?:January|February|March|April|May|June|July|August|September|October|November|December|" +
                    "Jan|Feb|Mar|Apr|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)";

    private static final Pattern EXPLICIT_DATE_OR_DURATION = Pattern.compile(
            "\\b(?:" +
                    "(?:by|before|until|on)\\s+(?:the\\s+)?(?:end\\s+of\\s+" + MONTHS + "(?:\\s+\\d{4})?|\\d{1,2}(?:st|nd|rd|th)?\\s+" + MONTHS + "(?:\\s+\\d{4})?|" + MONTHS + "\\s+\\d{1,2}(?:st|nd|rd|th)?(?:,?\\s*\\d{4})?|\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}|\\d{4}-\\d{2}-\\d{2}|(?:this|next)\\s+(?:Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday)|Monday|Tuesday|Wednesday|Thursday|Friday)" +
                    "|(?:\\d{1,2}(?:st|nd|rd|th)?\\s+" + MONTHS + "(?:\\s+\\d{4})?|" + MONTHS + "\\s+\\d{1,2}(?:st|nd|rd|th)?(?:,?\\s*\\d{4})?|\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}|\\d{4}-\\d{2}-\\d{2})" +
                    "|(?:(?:within|in)\\s+)?(?:\\d+|one|two|three|four|five|six|seven|eight|ten|twelve)\\s*(?:-|\\s)?(?:days?|weeks?|months?)" +
                    ")\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern VAGUE_TIMELINE = Pattern.compile(
            "\\b(as\\s+soon\\s+as\\s+possible|asap|quickly|soon|urgently|urgent|fast|immediately|right\\s+away|tight\\s+deadline)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final QuoteLocator quoteLocator;

    public DeadlineExtractor(QuoteLocator quoteLocator) {
        this.quoteLocator = quoteLocator;
    }

    public Optional<AnalyzedItem> extract(String original) {
        List<Span> explicitSpans = new ArrayList<>();
        Matcher matcher = EXPLICIT_DATE_OR_DURATION.matcher(original);
        while (matcher.find()) {
            if (!ExtractorSupport.isNegated(original, matcher.start())) {
                explicitSpans.add(quoteLocator.clipSpan(original, matcher.start(), matcher.end()));
            }
        }

        if (explicitSpans.size() > 1) {
            Span first = explicitSpans.get(0);
            Span second = explicitSpans.get(1);
            if (!first.quote().equalsIgnoreCase(second.quote())) {
                return Optional.of(new AnalyzedItem(
                        Category.DEADLINE,
                        Category.DEADLINE.getDefaultLabel(),
                        ItemStatus.UNCLEAR,
                        "Multiple target dates/durations stated (\"" + first.quote() + "\" and \"" + second.quote() + "\"); confirm the final deadline.",
                        first.quote(),
                        first.startIndex(),
                        first.endIndex()
                ));
            }
        }

        if (!explicitSpans.isEmpty()) {
            Span span = explicitSpans.get(0);
            return Optional.of(new AnalyzedItem(
                    Category.DEADLINE,
                    Category.DEADLINE.getDefaultLabel(),
                    ItemStatus.CONFIRMED,
                    "Explicit timeline or target date stated: \"" + span.quote() + "\".",
                    span.quote(),
                    span.startIndex(),
                    span.endIndex()
            ));
        }

        return ExtractorSupport.findFirstNonNegated(
                original,
                VAGUE_TIMELINE,
                Category.DEADLINE,
                ItemStatus.UNCLEAR,
                "\"{quote}\" does not give a calendar date or specific duration.",
                quoteLocator
        );
    }
}
