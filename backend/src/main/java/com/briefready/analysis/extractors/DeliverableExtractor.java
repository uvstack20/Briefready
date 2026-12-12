package com.briefready.analysis.extractors;

import com.briefready.analysis.AnalysisModels.AnalyzedDeliverable;
import com.briefready.analysis.AnalysisModels.AnalyzedItem;
import com.briefready.enums.Category;
import com.briefready.enums.ItemStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Derives deliverables strictly from CONFIRMED scope/pages and features items.
 * Project type alone (e.g., "website" without scope or features) does not produce
 * a deliverable so vague requests do not invent checklist items.
 */
@Component
public class DeliverableExtractor {

    public List<AnalyzedDeliverable> extract(List<AnalyzedItem> verifiedItems) {
        List<AnalyzedDeliverable> deliverables = new ArrayList<>();
        Set<String> seenQuotes = new LinkedHashSet<>();

        for (AnalyzedItem item : verifiedItems) {
            if (item.status() != ItemStatus.CONFIRMED || item.sourceQuote() == null) {
                continue;
            }
            if (item.category() != Category.PAGES_SCOPE && item.category() != Category.FEATURES) {
                continue;
            }

            String normalizedKey = item.sourceQuote().trim().toLowerCase();
            if (!seenQuotes.add(normalizedKey)) {
                continue;
            }

            String text = switch (item.category()) {
                case PAGES_SCOPE -> "Pages / Scope: " + item.sourceQuote();
                case FEATURES -> "Feature: " + capitalizeFirst(item.sourceQuote());
                default -> item.sourceQuote();
            };
            deliverables.add(new AnalyzedDeliverable(text, item.sourceQuote()));
        }

        return deliverables;
    }

    private String capitalizeFirst(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
