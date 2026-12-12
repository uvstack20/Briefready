package com.briefready.analysis.extractors;

import com.briefready.analysis.AnalysisModels.AnalyzedItem;
import com.briefready.analysis.QuoteLocator;
import com.briefready.enums.Category;
import com.briefready.enums.ItemStatus;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Pattern;

@Component
public class GeneralCategoryExtractor {

    private static final Pattern PROJECT_TYPE_CONFIRMED = Pattern.compile(
            "\\b(?:web\\s+application|web\\s+app|mobile\\s+app|iOS\\s+app|Android\\s+app|landing\\s+page|online\\s+store|e-?commerce\\s+(?:site|store|website)|portfolio\\s+(?:site|website)|SaaS\\s+platform|website|webapp|web\\s+portal|dashboard|API)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern BUDGET_CONFIRMED = Pattern.compile(
            "(?:(?:₹|\\$|€|£)\\s?\\d[\\d,]*(?:\\.\\d{1,2})?(?:\\s?[kKmM])?(?:\\s*-\\s*(?:₹|\\$|€|£)?\\s?\\d[\\d,]*(?:\\.\\d{1,2})?(?:\\s?[kKmM])?)?" +
                    "|\\b(?:USD|INR|EUR|GBP)\\s?\\d[\\d,]*(?:\\s?[kKmM])?\\b" +
                    "|\\b\\d[\\d,]*(?:\\s?[kKmM])?\\s*(?:USD|INR|EUR|GBP)\\b" +
                    "|\\bbudget(?:\\s+(?:of|is|around|up\\s+to|:))?\\s*(?:₹|\\$|€|£)?\\s?\\d[\\d,]*(?:\\.\\d{1,2})?(?:\\s?[kKmM])?\\b" +
                    "|\\b\\d+\\s?[kKmM]\\s+budget\\b)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern BUDGET_UNCLEAR = Pattern.compile(
            "\\b(?:cheap|affordable|low[- ]budget|budget[- ]friendly|flexible\\s+budget|reasonable\\s+price)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern DESIGN_CONFIRMED = Pattern.compile(
            "\\b(?:use\\s+our\\s+logo(?:\\s+and\\s+brand\\s+colou?rs)?|brand\\s+colou?rs|brand\\s+guidelines|style\\s+guide|design\\s+system|figma\\s+(?:file|link|designs?|mockups?)|colou?r\\s+palette|existing\\s+branding|our\\s+logo\\s+and\\s+brand)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern DESIGN_UNCLEAR = Pattern.compile(
            "(?:\\b(?:modern|clean|nice|beautiful|professional|sleek|minimal|premium|best)\\b|\\blike\\s+(?:(?-i:[A-Z][A-Za-z0-9.-]+)|airbnb|uber|amazon|shopify|netflix|stripe|spotify|instagram|notion)\\b)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern PLATFORM_CONFIRMED = Pattern.compile(
            "\\b(?:WordPress|Shopify|Webflow|Wix|Squarespace|React\\s+Native|React|Next\\.js|Vue\\.js|Vue|Angular|Spring\\s+Boot|Java|Node\\.js|Django|Flask|Laravel|Flutter|iOS|Android|HTML\\s*/\\s*CSS(?:\\s*/\\s*JS)?)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern PLATFORM_UNCLEAR = Pattern.compile(
            "\\b(?:scalable|standard\\s+stack|whatever\\s+tech|any\\s+platform)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern HOSTING_CONFIRMED = Pattern.compile(
            "\\b(?:we\\s+(?:already\\s+)?have\\s+a\\s+domain|domain\\s+(?:is\\s+)?registered|you\\s+host\\s+it|host\\s+on\\s+[A-Za-z0-9.-]+|deploy\\s+(?:to|on)\\s+[A-Za-z0-9.-]+|domain\\s+and\\s+hosting|Vercel|Netlify|AWS|DigitalOcean|cPanel|Cloudflare\\s+Pages)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern HOSTING_UNCLEAR = Pattern.compile(
            "\\b(?:need\\s+hosting|hosting\\s+tbd)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern AUDIENCE_CONFIRMED = Pattern.compile(
            "\\b(?:for\\s+(?:(?:small|local|independent|new|growing|busy)\\s+)*(?:business(?:es)?|restaurant\\s+owners?|clinics?|patients|students|teachers|freelancers|dentists|photographers|startups|B2B\\s+teams|local\\s+customers|customers|shoppers|parents)|target\\s+audience\\s+(?:is|are)\\s+[^.!?\n;]{3,55}|aimed\\s+at\\s+[^.!?\n;]{3,55}|built\\s+for\\s+[^.!?\n;]{3,55})\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern AUDIENCE_UNCLEAR = Pattern.compile(
            "\\b(?:for\\s+everyone|for\\s+anyone|general\\s+public)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern ACCEPTANCE_CONFIRMED = Pattern.compile(
            "\\b(?:done\\s+when\\s+[^.!?\n;]{3,75}|definition\\s+of\\s+done[^.!?\n;]{0,75}|acceptance\\s+criteria[^.!?\n;]{0,75}|must\\s+pass\\s+[^.!?\n;]{3,60}|signed\\s+off\\s+by\\s+[^.!?\n;]{2,50}|approved\\s+by\\s+[^.!?\n;]{2,50}|ready\\s+when\\s+[^.!?\n;]{3,60})",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern ACCEPTANCE_UNCLEAR = Pattern.compile(
            "\\b(?:user[- ]friendly|intuitive|robust|good|high[- ]quality)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final QuoteLocator quoteLocator;

    public GeneralCategoryExtractor(QuoteLocator quoteLocator) {
        this.quoteLocator = quoteLocator;
    }

    public Optional<AnalyzedItem> extractProjectType(String original) {
        return ExtractorSupport.findFirstNonNegated(
                original, PROJECT_TYPE_CONFIRMED, Category.PROJECT_TYPE, ItemStatus.CONFIRMED,
                "Project type explicitly stated: \"{quote}\".", quoteLocator
        );
    }

    public Optional<AnalyzedItem> extractBudget(String original) {
        return ExtractorSupport.findFirstNonNegated(
                original, BUDGET_CONFIRMED, Category.BUDGET, ItemStatus.CONFIRMED,
                "Budget explicitly stated: \"{quote}\".", quoteLocator
        ).or(() -> ExtractorSupport.findFirstNonNegated(
                original, BUDGET_UNCLEAR, Category.BUDGET, ItemStatus.UNCLEAR,
                "\"{quote}\" does not state a concrete budget figure or range.", quoteLocator
        ));
    }

    public Optional<AnalyzedItem> extractDesignBranding(String original) {
        return ExtractorSupport.findFirstNonNegated(
                original, DESIGN_CONFIRMED, Category.DESIGN_BRANDING, ItemStatus.CONFIRMED,
                "Design/branding guidance explicitly stated: \"{quote}\".", quoteLocator
        ).or(() -> ExtractorSupport.findFirstNonNegated(
                original, DESIGN_UNCLEAR, Category.DESIGN_BRANDING, ItemStatus.UNCLEAR,
                "\"{quote}\" is subjective and does not specify brand assets, colours, or layout references.", quoteLocator
        ));
    }

    public Optional<AnalyzedItem> extractPlatformTech(String original) {
        return ExtractorSupport.findFirstNonNegated(
                original, PLATFORM_CONFIRMED, Category.PLATFORM_TECH, ItemStatus.CONFIRMED,
                "Platform or technology explicitly stated: \"{quote}\".", quoteLocator
        ).or(() -> ExtractorSupport.findFirstNonNegated(
                original, PLATFORM_UNCLEAR, Category.PLATFORM_TECH, ItemStatus.UNCLEAR,
                "\"{quote}\" does not lock down a specific platform, framework, or scale target.", quoteLocator
        ));
    }

    public Optional<AnalyzedItem> extractHostingDomain(String original) {
        return ExtractorSupport.findFirstNonNegated(
                original, HOSTING_CONFIRMED, Category.HOSTING_DOMAIN, ItemStatus.CONFIRMED,
                "Hosting or domain arrangement explicitly stated: \"{quote}\".", quoteLocator
        ).or(() -> ExtractorSupport.findFirstNonNegated(
                original, HOSTING_UNCLEAR, Category.HOSTING_DOMAIN, ItemStatus.UNCLEAR,
                "\"{quote}\" mentions hosting without confirming ownership, provider, or domain status.", quoteLocator
        ));
    }

    public Optional<AnalyzedItem> extractTargetAudience(String original) {
        return ExtractorSupport.findFirstNonNegated(
                original, AUDIENCE_CONFIRMED, Category.TARGET_AUDIENCE, ItemStatus.CONFIRMED,
                "Target audience explicitly stated: \"{quote}\".", quoteLocator
        ).or(() -> ExtractorSupport.findFirstNonNegated(
                original, AUDIENCE_UNCLEAR, Category.TARGET_AUDIENCE, ItemStatus.UNCLEAR,
                "\"{quote}\" is too broad to guide content, tone, or user-flow priorities.", quoteLocator
        ));
    }

    public Optional<AnalyzedItem> extractAcceptanceCriteria(String original) {
        return ExtractorSupport.findFirstNonNegated(
                original, ACCEPTANCE_CONFIRMED, Category.ACCEPTANCE_CRITERIA, ItemStatus.CONFIRMED,
                "Definition of done explicitly stated: \"{quote}\".", quoteLocator
        ).or(() -> ExtractorSupport.findFirstNonNegated(
                original, ACCEPTANCE_UNCLEAR, Category.ACCEPTANCE_CRITERIA, ItemStatus.UNCLEAR,
                "\"{quote}\" is subjective and does not specify objective sign-off criteria.", quoteLocator
        ));
    }
}
