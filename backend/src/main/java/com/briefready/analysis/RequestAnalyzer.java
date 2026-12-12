package com.briefready.analysis;

import com.briefready.analysis.AnalysisModels.AnalysisResult;
import com.briefready.analysis.AnalysisModels.AnalyzedDeliverable;
import com.briefready.analysis.AnalysisModels.AnalyzedItem;
import com.briefready.analysis.AnalysisModels.AnalyzedQuestion;
import com.briefready.analysis.AnalysisModels.AnalyzedVagueTerm;
import com.briefready.analysis.AnalysisModels.ComposedBrief;
import com.briefready.analysis.extractors.ConstraintExtractor;
import com.briefready.analysis.extractors.DeadlineExtractor;
import com.briefready.analysis.extractors.DeliverableExtractor;
import com.briefready.analysis.extractors.FeatureExtractor;
import com.briefready.analysis.extractors.GeneralCategoryExtractor;
import com.briefready.analysis.extractors.PageCountExtractor;
import com.briefready.analysis.extractors.ResponsibilityExtractor;
import com.briefready.enums.Category;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class RequestAnalyzer {

    public static final String ANALYZER_VERSION = "1.1.0";

    private final TextNormalizer textNormalizer;
    private final SentenceSplitter sentenceSplitter;
    private final QuoteLocator quoteLocator;
    private final VagueTermDetector vagueTermDetector;
    private final PageCountExtractor pageCountExtractor;
    private final FeatureExtractor featureExtractor;
    private final DeadlineExtractor deadlineExtractor;
    private final ResponsibilityExtractor responsibilityExtractor;
    private final ConstraintExtractor constraintExtractor;
    private final GeneralCategoryExtractor generalCategoryExtractor;
    private final DeliverableExtractor deliverableExtractor;
    private final GapDetector gapDetector;
    private final QuestionGenerator questionGenerator;
    private final BriefComposer briefComposer;

    public RequestAnalyzer(
            TextNormalizer textNormalizer,
            SentenceSplitter sentenceSplitter,
            QuoteLocator quoteLocator,
            VagueTermDetector vagueTermDetector,
            PageCountExtractor pageCountExtractor,
            FeatureExtractor featureExtractor,
            DeadlineExtractor deadlineExtractor,
            ResponsibilityExtractor responsibilityExtractor,
            ConstraintExtractor constraintExtractor,
            GeneralCategoryExtractor generalCategoryExtractor,
            DeliverableExtractor deliverableExtractor,
            GapDetector gapDetector,
            QuestionGenerator questionGenerator,
            BriefComposer briefComposer
    ) {
        this.textNormalizer = textNormalizer;
        this.sentenceSplitter = sentenceSplitter;
        this.quoteLocator = quoteLocator;
        this.vagueTermDetector = vagueTermDetector;
        this.pageCountExtractor = pageCountExtractor;
        this.featureExtractor = featureExtractor;
        this.deadlineExtractor = deadlineExtractor;
        this.responsibilityExtractor = responsibilityExtractor;
        this.constraintExtractor = constraintExtractor;
        this.generalCategoryExtractor = generalCategoryExtractor;
        this.deliverableExtractor = deliverableExtractor;
        this.gapDetector = gapDetector;
        this.questionGenerator = questionGenerator;
        this.briefComposer = briefComposer;
    }

    public AnalysisResult analyze(String rawOriginalRequest, String requestedProjectName) {
        String original = rawOriginalRequest == null ? "" : rawOriginalRequest.trim();
        // Split sentences on a working pass to validate structural boundaries cleanly while keeping original untouched
        sentenceSplitter.split(original);

        Map<Category, List<AnalyzedItem>> byCategory = new EnumMap<>(Category.class);

        addIfPresent(byCategory, Category.PROJECT_TYPE, generalCategoryExtractor.extractProjectType(original));
        addIfPresent(byCategory, Category.PAGES_SCOPE, pageCountExtractor.extract(original));

        List<AnalyzedItem> featureItems = featureExtractor.extract(original);
        if (!featureItems.isEmpty()) {
            byCategory.put(Category.FEATURES, featureItems);
        }

        addIfPresent(byCategory, Category.CONTENT_OWNERSHIP, responsibilityExtractor.extractContentOwnership(original));
        addIfPresent(byCategory, Category.DEADLINE, deadlineExtractor.extract(original));
        addIfPresent(byCategory, Category.BUDGET, generalCategoryExtractor.extractBudget(original));
        addIfPresent(byCategory, Category.DESIGN_BRANDING, generalCategoryExtractor.extractDesignBranding(original));
        addIfPresent(byCategory, Category.PLATFORM_TECH, generalCategoryExtractor.extractPlatformTech(original));
        addIfPresent(byCategory, Category.HOSTING_DOMAIN, generalCategoryExtractor.extractHostingDomain(original));
        addIfPresent(byCategory, Category.TARGET_AUDIENCE, generalCategoryExtractor.extractTargetAudience(original));
        addIfPresent(byCategory, Category.RESPONSIBILITIES, responsibilityExtractor.extractResponsibilities(original));
        addIfPresent(byCategory, Category.ACCEPTANCE_CRITERIA, generalCategoryExtractor.extractAcceptanceCriteria(original));

        List<AnalyzedItem> constraints = constraintExtractor.extract(original);
        if (!constraints.isEmpty()) {
            byCategory.put(Category.CONSTRAINTS, constraints);
        }

        List<AnalyzedItem> orderedItems = new ArrayList<>();
        for (Category category : gapDetector.requiredCategories()) {
            List<AnalyzedItem> found = byCategory.get(category);
            if (found == null || found.isEmpty()) {
                orderedItems.add(gapDetector.createMissingItem(category));
            } else {
                orderedItems.addAll(found);
            }
        }
        if (byCategory.containsKey(Category.CONSTRAINTS)) {
            orderedItems.addAll(byCategory.get(Category.CONSTRAINTS));
        }

        List<AnalyzedItem> verifiedItems = orderedItems.stream()
                .map(item -> quoteLocator.verifyOrDowngrade(original, item))
                .toList();

        List<AnalyzedVagueTerm> vagueTerms = vagueTermDetector.detect(original);
        List<AnalyzedDeliverable> deliverables = deliverableExtractor.extract(verifiedItems);
        List<AnalyzedQuestion> questions = questionGenerator.generate(verifiedItems, vagueTerms);

        String projectName = (requestedProjectName != null && !requestedProjectName.isBlank())
                ? requestedProjectName.trim()
                : textNormalizer.deriveProjectName(original);

        ComposedBrief brief = briefComposer.compose(projectName, verifiedItems, questions);

        return new AnalysisResult(
                ANALYZER_VERSION,
                projectName,
                original,
                verifiedItems,
                vagueTerms,
                brief,
                deliverables,
                questions
        );
    }

    private void addIfPresent(Map<Category, List<AnalyzedItem>> map, Category category, Optional<AnalyzedItem> maybeItem) {
        maybeItem.ifPresent(item -> map.put(category, List.of(item)));
    }
}
