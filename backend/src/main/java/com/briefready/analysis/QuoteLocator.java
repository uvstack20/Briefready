package com.briefready.analysis;

import com.briefready.analysis.AnalysisModels.AnalyzedItem;
import com.briefready.analysis.AnalysisModels.AnalyzedVagueTerm;
import com.briefready.enums.ItemStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class QuoteLocator {

    private static final Logger log = LoggerFactory.getLogger(QuoteLocator.class);
    public static final int MAX_QUOTE_LENGTH = 120;

    public record Span(String quote, int startIndex, int endIndex) {
    }

    public boolean isValidSpan(String original, String quote, Integer startIndex, Integer endIndex) {
        if (original == null || quote == null || startIndex == null || endIndex == null) {
            return false;
        }
        if (startIndex < 0 || endIndex > original.length() || startIndex >= endIndex) {
            return false;
        }
        return original.substring(startIndex, endIndex).equals(quote);
    }

    public AnalyzedItem verifyOrDowngrade(String original, AnalyzedItem item) {
        if (item.status() == ItemStatus.MISSING) {
            if (item.sourceQuote() != null || item.startIndex() != null || item.endIndex() != null) {
                log.warn("Missing item for category {} unexpectedly carried quote metadata; clearing quote", item.category());
                return new AnalyzedItem(item.category(), item.label(), ItemStatus.MISSING, item.detail(), null, null, null);
            }
            return item;
        }

        if (item.sourceQuote() == null && item.status() == ItemStatus.UNCLEAR) {
            return item;
        }

        if (isValidSpan(original, item.sourceQuote(), item.startIndex(), item.endIndex())) {
            return item;
        }

        log.warn("Quote verification failed for category {} (quote='{}', range=[{}, {}]); downgrading to UNCLEAR",
                item.category(), item.sourceQuote(), item.startIndex(), item.endIndex());
        return new AnalyzedItem(
                item.category(),
                item.label(),
                ItemStatus.UNCLEAR,
                "Referenced wording could not be verified verbatim against the request; confirm this requirement with the client.",
                null,
                null,
                null
        );
    }

    public Optional<AnalyzedVagueTerm> verifyVagueTerm(String original, AnalyzedVagueTerm flag) {
        if (isValidSpan(original, flag.quote(), flag.startIndex(), flag.endIndex())) {
            return Optional.of(flag);
        }
        log.warn("Vague-term quote verification failed for term '{}' (quote='{}', range=[{}, {}])",
                flag.term(), flag.quote(), flag.startIndex(), flag.endIndex());
        return Optional.empty();
    }

    public Span clipSpan(String original, int rawStart, int rawEnd) {
        int start = Math.max(0, rawStart);
        int end = Math.min(original.length(), rawEnd);
        while (start < end && Character.isWhitespace(original.charAt(start))) {
            start++;
        }
        while (end > start && Character.isWhitespace(original.charAt(end - 1))) {
            end--;
        }
        if (end - start > MAX_QUOTE_LENGTH) {
            int cut = original.lastIndexOf(' ', start + MAX_QUOTE_LENGTH);
            if (cut > start + 20) {
                end = cut;
            } else {
                end = start + MAX_QUOTE_LENGTH;
            }
        }
        return new Span(original.substring(start, end), start, end);
    }

    public Span expandToContext(String original, int matchStart, int matchEnd, int wordsBefore, int wordsAfter) {
        int start = matchStart;
        int wordsLeft = wordsBefore;
        while (start > 0 && wordsLeft > 0) {
            int probe = start - 1;
            while (probe >= 0 && Character.isWhitespace(original.charAt(probe))) {
                probe--;
            }
            if (probe < 0 || isSentenceBreak(original.charAt(probe))) {
                break;
            }
            while (probe >= 0 && !Character.isWhitespace(original.charAt(probe)) && !isSentenceBreak(original.charAt(probe))) {
                probe--;
            }
            start = probe + 1;
            wordsLeft--;
        }

        int end = matchEnd;
        int wordsRight = wordsAfter;
        while (end < original.length() && wordsRight > 0) {
            int probe = end;
            while (probe < original.length() && Character.isWhitespace(original.charAt(probe))) {
                probe++;
            }
            if (probe >= original.length() || isSentenceBreak(original.charAt(probe))) {
                break;
            }
            while (probe < original.length() && !Character.isWhitespace(original.charAt(probe)) && !isSentenceBreak(original.charAt(probe))) {
                probe++;
            }
            end = probe;
            wordsRight--;
        }

        return clipSpan(original, start, end);
    }

    private boolean isSentenceBreak(char ch) {
        return ch == '.' || ch == '!' || ch == '?' || ch == '\n' || ch == '\r' || ch == ';';
    }
}
