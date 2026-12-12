package com.briefready.analysis;

import com.briefready.analysis.AnalysisModels.AnalyzedItem;
import com.briefready.analysis.AnalysisModels.AnalyzedQuestion;
import com.briefready.analysis.AnalysisModels.AnalyzedVagueTerm;
import com.briefready.enums.Category;
import com.briefready.enums.ItemStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class QuestionGenerator {

    private static final Map<Category, String> MISSING_QUESTIONS = new EnumMap<>(Category.class);
    private static final Map<Category, String> UNCLEAR_QUESTIONS = new EnumMap<>(Category.class);

    static {
        MISSING_QUESTIONS.put(Category.PROJECT_TYPE,
                "What type of product do you need built (for example, a marketing website, online store, or web app)?");
        MISSING_QUESTIONS.put(Category.PAGES_SCOPE,
                "Which specific pages or screens do you need included in the first version?");
        MISSING_QUESTIONS.put(Category.FEATURES,
                "What key actions should visitors or users be able to do (e.g., contact form, booking, payments, login)?");
        MISSING_QUESTIONS.put(Category.CONTENT_OWNERSHIP,
                "Who will provide the written text, photos, and logo, and when will they be ready?");
        MISSING_QUESTIONS.put(Category.DEADLINE,
                "What target date or timeframe do you need the project live by?");
        MISSING_QUESTIONS.put(Category.BUDGET,
                "What budget range have you allocated for this project?");
        MISSING_QUESTIONS.put(Category.DESIGN_BRANDING,
                "Do you have existing brand guidelines, a logo, or 2–3 reference websites whose look you like?");
        MISSING_QUESTIONS.put(Category.PLATFORM_TECH,
                "Do you prefer a specific platform or technology (such as WordPress, Shopify, or a custom build), or are you open to recommendations?");
        MISSING_QUESTIONS.put(Category.HOSTING_DOMAIN,
                "Do you already own a domain name and hosting account, or do you need help setting those up?");
        MISSING_QUESTIONS.put(Category.TARGET_AUDIENCE,
                "Who are the primary users or customers this project is aimed at?");
        MISSING_QUESTIONS.put(Category.RESPONSIBILITIES,
                "Which parts will your team handle versus what you expect us to deliver and maintain?");
        MISSING_QUESTIONS.put(Category.ACCEPTANCE_CRITERIA,
                "What needs to be true for you to consider the project finished and ready to sign off?");

        UNCLEAR_QUESTIONS.put(Category.PROJECT_TYPE,
                "Could you clarify the exact type of product you need delivered?");
        UNCLEAR_QUESTIONS.put(Category.PAGES_SCOPE,
                "Can you confirm the exact list and count of pages or screens so we can lock the scope?");
        UNCLEAR_QUESTIONS.put(Category.FEATURES,
                "Could you list the exact features you need so nothing is assumed?");
        UNCLEAR_QUESTIONS.put(Category.CONTENT_OWNERSHIP,
                "Can you confirm who is responsible for delivering the final text and images, and by when?");
        UNCLEAR_QUESTIONS.put(Category.DEADLINE,
                "Could you share a specific target launch date or number of weeks instead of a general timeframe?");
        UNCLEAR_QUESTIONS.put(Category.BUDGET,
                "Could you share a concrete budget range so we can match the scope to it?");
        UNCLEAR_QUESTIONS.put(Category.DESIGN_BRANDING,
                "Could you share concrete visual references, colours, or brand assets to clarify the style you want?");
        UNCLEAR_QUESTIONS.put(Category.PLATFORM_TECH,
                "Do you have specific technical, traffic, or platform constraints we should design for?");
        UNCLEAR_QUESTIONS.put(Category.HOSTING_DOMAIN,
                "Could you confirm whether you already have a domain and where the site should be hosted?");
        UNCLEAR_QUESTIONS.put(Category.TARGET_AUDIENCE,
                "Can you describe your specific target customer group and their main goal on the site?");
        UNCLEAR_QUESTIONS.put(Category.ACCEPTANCE_CRITERIA,
                "How will we test and verify that the finished project meets your expectations?");
    }

    public List<AnalyzedQuestion> generate(List<AnalyzedItem> items, List<AnalyzedVagueTerm> vagueTerms) {
        Map<String, AnalyzedQuestion> deduped = new LinkedHashMap<>();

        // Priority order from specification:
        // 1 = blocks starting work (PAGES_SCOPE, DEADLINE, PROJECT_TYPE, ACCEPTANCE_CRITERIA)
        // 2 = affects cost/design (BUDGET, CONTENT_OWNERSHIP, DESIGN_BRANDING, FEATURES, RESPONSIBILITIES)
        // 3 = can be settled later (HOSTING_DOMAIN, TARGET_AUDIENCE, PLATFORM_TECH, CONSTRAINTS)
        for (AnalyzedItem item : items) {
            if (item.status() == ItemStatus.CONFIRMED) {
                continue;
            }
            String text = item.status() == ItemStatus.UNCLEAR
                    ? UNCLEAR_QUESTIONS.getOrDefault(item.category(), MISSING_QUESTIONS.get(item.category()))
                    : MISSING_QUESTIONS.get(item.category());

            if (text != null) {
                String key = item.category().name();
                deduped.putIfAbsent(key, new AnalyzedQuestion(priorityFor(item.category()), item.category(), text));
            }
        }

        for (AnalyzedVagueTerm flag : vagueTerms) {
            Category category = flag.category() != null ? flag.category() : Category.FEATURES;
            String key = category.name();
            if (!deduped.containsKey(key) && flag.suggestedQuestion() != null && !flag.suggestedQuestion().isBlank()) {
                deduped.put(key, new AnalyzedQuestion(priorityFor(category), category, flag.suggestedQuestion()));
            } else if (flag.suggestedQuestion() != null && !flag.suggestedQuestion().isBlank()) {
                // Ensure vague terms belonging to an otherwise CONFIRMED category still produce a question
                String vagueKey = key + "::" + flag.term().toLowerCase();
                boolean categoryAlreadyQuestioned = deduped.containsKey(key);
                if (!categoryAlreadyQuestioned) {
                    deduped.putIfAbsent(vagueKey, new AnalyzedQuestion(priorityFor(category), category, flag.suggestedQuestion()));
                }
            }
        }

        List<AnalyzedQuestion> sorted = new ArrayList<>(deduped.values());
        sorted.sort(Comparator
                .comparingInt(AnalyzedQuestion::priority)
                .thenComparingInt(q -> categoryTieBreakOrder(q.category())));
        return sorted;
    }

    public int priorityFor(Category category) {
        return switch (category) {
            case PAGES_SCOPE, DEADLINE, PROJECT_TYPE, ACCEPTANCE_CRITERIA -> 1;
            case BUDGET, CONTENT_OWNERSHIP, DESIGN_BRANDING, FEATURES, RESPONSIBILITIES -> 2;
            case HOSTING_DOMAIN, TARGET_AUDIENCE, PLATFORM_TECH, CONSTRAINTS -> 3;
        };
    }

    private int categoryTieBreakOrder(Category category) {
        return switch (category) {
            case PAGES_SCOPE -> 1;
            case DEADLINE -> 2;
            case PROJECT_TYPE -> 3;
            case ACCEPTANCE_CRITERIA -> 4;
            case BUDGET -> 5;
            case CONTENT_OWNERSHIP -> 6;
            case DESIGN_BRANDING -> 7;
            case FEATURES -> 8;
            case RESPONSIBILITIES -> 9;
            case HOSTING_DOMAIN -> 10;
            case TARGET_AUDIENCE -> 11;
            case PLATFORM_TECH -> 12;
            case CONSTRAINTS -> 13;
        };
    }
}
