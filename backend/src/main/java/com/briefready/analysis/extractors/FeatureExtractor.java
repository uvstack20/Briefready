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
public class FeatureExtractor {

    private static final Pattern FEATURE_PATTERN = Pattern.compile(
            "\\b(" +
                    "contact\\s+form|inquiry\\s+form|lead\\s+form|" +
                    "appointment\\s+(?:booking|scheduling)|booking\\s+(?:system|calendar|engine)|booking|" +
                    "user\\s+login|user\\s+accounts?|authentication|sign[- ]?up|login|" +
                    "payment\\s+(?:gateway|integration|processing)|online\\s+payments?|stripe|razorpay|paypal|payments?|checkout|shopping\\s+cart|" +
                    "admin\\s+(?:dashboard|panel)|dashboard|analytics|" +
                    "photo\\s+gallery|image\\s+gallery|gallery|" +
                    "search\\s+(?:bar|filter|functionality)|newsletter|live\\s+chat|notifications?|blog|cms|reviews" +
                    ")\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern VAGUE_FEATURES = Pattern.compile(
            "\\b(basic\\s+features|standard\\s+features|some\\s+features|etc\\.?)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final QuoteLocator quoteLocator;

    public FeatureExtractor(QuoteLocator quoteLocator) {
        this.quoteLocator = quoteLocator;
    }

    public List<AnalyzedItem> extract(String original) {
        List<AnalyzedItem> items = new ArrayList<>();
        List<int[]> occupiedRanges = new ArrayList<>();

        Matcher matcher = FEATURE_PATTERN.matcher(original);
        while (matcher.find()) {
            int start = matcher.start();
            int end = matcher.end();
            if (overlaps(occupiedRanges, start, end) || ExtractorSupport.isNegated(original, start)) {
                continue;
            }
            occupiedRanges.add(new int[]{start, end});
            Span span = quoteLocator.clipSpan(original, start, end);
            items.add(new AnalyzedItem(
                    Category.FEATURES,
                    Category.FEATURES.getDefaultLabel(),
                    ItemStatus.CONFIRMED,
                    "Requested feature explicitly stated: \"" + span.quote() + "\".",
                    span.quote(),
                    span.startIndex(),
                    span.endIndex()
            ));
        }

        if (!items.isEmpty()) {
            return items;
        }

        ExtractorSupport.findFirstNonNegated(
                original,
                VAGUE_FEATURES,
                Category.FEATURES,
                ItemStatus.UNCLEAR,
                "\"{quote}\" mentions capabilities without listing exact functional features.",
                quoteLocator
        ).ifPresent(items::add);

        return items;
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
