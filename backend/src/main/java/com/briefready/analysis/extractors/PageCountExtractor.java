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
public class PageCountExtractor {

    private static final Pattern EXPLICIT_COUNT = Pattern.compile(
            "\\b(\\d+|one|two|three|four|five|six|seven|eight|nine|ten|twelve)\\s+(pages?|screens?|views?)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern NAMED_PAGE_WORD = Pattern.compile(
            "\\b(home|about(?:\\s+us)?|contact(?:\\s+us)?|pricing|services|faq|portfolio|blog|gallery|shop|store|booking|testimonials)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern EXPLICIT_PAGE_LIST = Pattern.compile(
            "\\b(?:home|about(?:\\s+us)?|contact(?:\\s+us)?|pricing|services|faq|portfolio)(?:\\s*(?:,|/|and)\\s*(?:home|about(?:\\s+us)?|contact(?:\\s+us)?|pricing|services|faq|portfolio|blog|gallery|shop)){1,8}(?:\\s+pages?)?\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern VAGUE_SCOPE = Pattern.compile(
            "\\b(a\\s+few\\s+(?:pages?|screens?)|some\\s+(?:pages?|screens?)|several\\s+(?:pages?|screens?)|simple)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final QuoteLocator quoteLocator;

    public PageCountExtractor(QuoteLocator quoteLocator) {
        this.quoteLocator = quoteLocator;
    }

    public Optional<AnalyzedItem> extract(String original) {
        List<Span> countSpans = new ArrayList<>();
        List<Integer> parsedCounts = new ArrayList<>();

        Matcher countMatcher = EXPLICIT_COUNT.matcher(original);
        while (countMatcher.find()) {
            if (!ExtractorSupport.isNegated(original, countMatcher.start())) {
                countSpans.add(quoteLocator.clipSpan(original, countMatcher.start(), countMatcher.end()));
                parsedCounts.add(parseWordOrInt(countMatcher.group(1)));
            }
        }

        if (countSpans.size() > 1 && parsedCounts.stream().distinct().count() > 1) {
            Span first = countSpans.get(0);
            Span second = countSpans.get(1);
            return Optional.of(new AnalyzedItem(
                    Category.PAGES_SCOPE,
                    Category.PAGES_SCOPE.getDefaultLabel(),
                    ItemStatus.UNCLEAR,
                    "Conflicting page counts mentioned (\"" + first.quote() + "\" vs \"" + second.quote() + "\"); confirm exact scope.",
                    first.quote(),
                    first.startIndex(),
                    first.endIndex()
            ));
        }

        if (!countSpans.isEmpty()) {
            Span primary = countSpans.get(0);
            int declaredCount = parsedCounts.get(0);
            List<Span> namedSections = findNamedSectionsAfter(original, primary.endIndex());
            if (namedSections.size() >= declaredCount && declaredCount <= 4 && namedSections.size() >= 3) {
                String addedSummary = namedSections.stream().map(Span::quote).reduce((a, b) -> a + ", " + b).orElse("");
                return Optional.of(new AnalyzedItem(
                        Category.PAGES_SCOPE,
                        Category.PAGES_SCOPE.getDefaultLabel(),
                        ItemStatus.UNCLEAR,
                        "Scope conflict: \"" + primary.quote() + "\" is stated alongside additional sections (\"" + addedSummary + "\"); confirm the final page count.",
                        primary.quote(),
                        primary.startIndex(),
                        primary.endIndex()
                ));
            }
            return Optional.of(new AnalyzedItem(
                    Category.PAGES_SCOPE,
                    Category.PAGES_SCOPE.getDefaultLabel(),
                    ItemStatus.CONFIRMED,
                    "Explicit page/screen scope stated: \"" + primary.quote() + "\".",
                    primary.quote(),
                    primary.startIndex(),
                    primary.endIndex()
            ));
        }

        Matcher listMatcher = EXPLICIT_PAGE_LIST.matcher(original);
        if (listMatcher.find() && !ExtractorSupport.isNegated(original, listMatcher.start())) {
            Span span = quoteLocator.clipSpan(original, listMatcher.start(), listMatcher.end());
            return Optional.of(new AnalyzedItem(
                    Category.PAGES_SCOPE,
                    Category.PAGES_SCOPE.getDefaultLabel(),
                    ItemStatus.CONFIRMED,
                    "Specific pages listed: \"" + span.quote() + "\".",
                    span.quote(),
                    span.startIndex(),
                    span.endIndex()
            ));
        }

        return ExtractorSupport.findFirstNonNegated(
                original,
                VAGUE_SCOPE,
                Category.PAGES_SCOPE,
                ItemStatus.UNCLEAR,
                "\"{quote}\" leaves the exact number of pages or screens unspecified.",
                quoteLocator
        );
    }

    private List<Span> findNamedSectionsAfter(String original, int afterIndex) {
        List<Span> found = new ArrayList<>();
        Matcher matcher = NAMED_PAGE_WORD.matcher(original);
        while (matcher.find()) {
            if (matcher.start() >= afterIndex && !ExtractorSupport.isNegated(original, matcher.start())) {
                found.add(quoteLocator.clipSpan(original, matcher.start(), matcher.end()));
            }
        }
        return found;
    }

    private int parseWordOrInt(String raw) {
        return switch (raw.toLowerCase()) {
            case "one" -> 1;
            case "two" -> 2;
            case "three" -> 3;
            case "four" -> 4;
            case "five" -> 5;
            case "six" -> 6;
            case "seven" -> 7;
            case "eight" -> 8;
            case "nine" -> 9;
            case "ten" -> 10;
            case "twelve" -> 12;
            default -> {
                try {
                    yield Integer.parseInt(raw);
                } catch (NumberFormatException ex) {
                    yield 0;
                }
            }
        };
    }
}
