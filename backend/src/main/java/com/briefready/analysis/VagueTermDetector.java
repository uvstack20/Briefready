package com.briefready.analysis;

import com.briefready.analysis.AnalysisModels.AnalyzedVagueTerm;
import com.briefready.analysis.QuoteLocator.Span;
import com.briefready.enums.Category;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class VagueTermDetector {

    private record DictionaryEntry(
            String term,
            String pattern,
            Category category,
            String whyItMatters,
            String question
    ) {
    }

    private record CompiledRule(
            DictionaryEntry entry,
            Pattern compiledPattern
    ) {
    }

    private final List<CompiledRule> rules;
    private final QuoteLocator quoteLocator;

    public VagueTermDetector(ObjectMapper objectMapper, QuoteLocator quoteLocator) {
        this.quoteLocator = quoteLocator;
        this.rules = loadRules(objectMapper);
    }

    private List<CompiledRule> loadRules(ObjectMapper objectMapper) {
        ClassPathResource resource = new ClassPathResource("analysis/vague-terms.json");
        try (InputStream is = resource.getInputStream()) {
            List<DictionaryEntry> entries = objectMapper.readValue(is, new TypeReference<>() {});
            List<CompiledRule> compiled = new ArrayList<>(entries.size());
            for (DictionaryEntry entry : entries) {
                Pattern pattern = Pattern.compile(entry.pattern(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
                compiled.add(new CompiledRule(entry, pattern));
            }
            return List.copyOf(compiled);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load analysis/vague-terms.json", ex);
        }
    }

    public List<AnalyzedVagueTerm> detect(String original) {
        List<AnalyzedVagueTerm> findings = new ArrayList<>();
        Set<String> seenTermAtPos = new HashSet<>();

        for (CompiledRule rule : rules) {
            Matcher matcher = rule.compiledPattern().matcher(original);
            while (matcher.find()) {
                int matchStart = matcher.start();
                int matchEnd = matcher.end();
                String key = rule.entry().term().toLowerCase() + "@" + matchStart;
                if (!seenTermAtPos.add(key)) {
                    continue;
                }

                Span contextSpan = quoteLocator.expandToContext(original, matchStart, matchEnd, 1, 1);
                AnalyzedVagueTerm candidate = new AnalyzedVagueTerm(
                        rule.entry().term(),
                        contextSpan.quote(),
                        contextSpan.startIndex(),
                        contextSpan.endIndex(),
                        rule.entry().whyItMatters(),
                        rule.entry().category(),
                        rule.entry().question()
                );
                quoteLocator.verifyVagueTerm(original, candidate).ifPresent(findings::add);
            }
        }

        findings.sort(Comparator.comparingInt(AnalyzedVagueTerm::startIndex));
        return findings;
    }
}
