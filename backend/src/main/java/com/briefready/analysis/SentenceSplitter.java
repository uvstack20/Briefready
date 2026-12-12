package com.briefready.analysis;

import com.briefready.analysis.AnalysisModels.SentenceSpan;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class SentenceSplitter {

    private static final Pattern BOUNDARY = Pattern.compile("(?:(?<!\\d)\\.(?!\\d)|[!?\\n;]+)");

    public List<SentenceSpan> split(String original) {
        List<SentenceSpan> spans = new ArrayList<>();
        if (original == null || original.isEmpty()) {
            return spans;
        }

        Matcher matcher = BOUNDARY.matcher(original);
        int cursor = 0;
        while (matcher.find()) {
            addTrimmedSpan(original, cursor, matcher.start(), spans);
            cursor = matcher.end();
        }
        addTrimmedSpan(original, cursor, original.length(), spans);
        return spans;
    }

    private void addTrimmedSpan(String original, int rawStart, int rawEnd, List<SentenceSpan> spans) {
        int start = rawStart;
        int end = rawEnd;
        while (start < end && Character.isWhitespace(original.charAt(start))) {
            start++;
        }
        while (end > start && Character.isWhitespace(original.charAt(end - 1))) {
            end--;
        }
        if (start < end) {
            spans.add(new SentenceSpan(original.substring(start, end), start, end));
        }
    }
}
