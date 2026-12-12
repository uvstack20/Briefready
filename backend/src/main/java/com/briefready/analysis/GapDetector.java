package com.briefready.analysis;

import com.briefready.analysis.AnalysisModels.AnalyzedItem;
import com.briefready.enums.Category;
import com.briefready.enums.ItemStatus;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class GapDetector {

    private static final Map<Category, String> MISSING_REASONS = new EnumMap<>(Category.class);

    static {
        MISSING_REASONS.put(Category.PROJECT_TYPE,
                "The request does not state what kind of product is being built (website, web app, mobile app, store, etc.).");
        MISSING_REASONS.put(Category.PAGES_SCOPE,
                "No page count, screen list, or scope boundary is stated, which prevents accurate estimation.");
        MISSING_REASONS.put(Category.FEATURES,
                "No specific functional features (such as forms, booking, login, or payments) are stated.");
        MISSING_REASONS.put(Category.CONTENT_OWNERSHIP,
                "It is unclear who will supply the written copy, images, and brand assets.");
        MISSING_REASONS.put(Category.DEADLINE,
                "No target launch date, milestone, or delivery duration is provided.");
        MISSING_REASONS.put(Category.BUDGET,
                "No budget range or cost ceiling is stated.");
        MISSING_REASONS.put(Category.DESIGN_BRANDING,
                "No brand assets, style guide, colour palette, or design references are mentioned.");
        MISSING_REASONS.put(Category.PLATFORM_TECH,
                "No preferred platform, CMS, or technology stack is specified.");
        MISSING_REASONS.put(Category.HOSTING_DOMAIN,
                "Domain ownership and hosting responsibilities are not mentioned.");
        MISSING_REASONS.put(Category.TARGET_AUDIENCE,
                "The intended end-users or target audience are not identified.");
        MISSING_REASONS.put(Category.RESPONSIBILITIES,
                "Who handles tasks like testing, deployment, and post-launch maintenance is not stated.");
        MISSING_REASONS.put(Category.ACCEPTANCE_CRITERIA,
                "No definition of done or approval criteria is stated for project completion.");
    }

    public List<Category> requiredCategories() {
        return List.of(
                Category.PROJECT_TYPE,
                Category.PAGES_SCOPE,
                Category.FEATURES,
                Category.CONTENT_OWNERSHIP,
                Category.DEADLINE,
                Category.BUDGET,
                Category.DESIGN_BRANDING,
                Category.PLATFORM_TECH,
                Category.HOSTING_DOMAIN,
                Category.TARGET_AUDIENCE,
                Category.RESPONSIBILITIES,
                Category.ACCEPTANCE_CRITERIA
        );
    }

    public AnalyzedItem createMissingItem(Category category) {
        String reason = MISSING_REASONS.getOrDefault(
                category,
                "This requirement was not stated in the original request and needs client confirmation."
        );
        return new AnalyzedItem(
                category,
                category.getDefaultLabel(),
                ItemStatus.MISSING,
                reason,
                null,
                null,
                null
        );
    }
}
