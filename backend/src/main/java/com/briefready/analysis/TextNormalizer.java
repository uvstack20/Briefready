package com.briefready.analysis;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class TextNormalizer {

    private static final Pattern MULTI_WHITESPACE = Pattern.compile("\\s+");

    public String normalizeWhitespace(String input) {
        if (input == null) {
            return "";
        }
        return MULTI_WHITESPACE.matcher(input.trim()).replaceAll(" ");
    }

    public String deriveProjectName(String originalRequest) {
        String collapsed = normalizeWhitespace(originalRequest);
        if (collapsed.length() <= 60) {
            return collapsed;
        }
        int cut = collapsed.lastIndexOf(' ', 60);
        if (cut < 20) {
            cut = 60;
        }
        return collapsed.substring(0, cut).replaceAll("[,:;.-]+$", "") + "…";
    }
}
