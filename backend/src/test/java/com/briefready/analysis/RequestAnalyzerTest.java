package com.briefready.analysis;

import com.briefready.analysis.AnalysisModels.AnalysisResult;
import com.briefready.analysis.AnalysisModels.AnalyzedItem;
import com.briefready.analysis.extractors.*;
import com.briefready.dto.response.BriefFieldResponse;
import com.briefready.dto.response.ReviewResponse;
import com.briefready.enums.BriefFieldStatus;
import com.briefready.enums.Category;
import com.briefready.enums.ItemStatus;
import com.briefready.exception.InvalidRequestException;
import com.briefready.mapper.ReviewMapper;
import com.briefready.repository.ProjectRepository;
import com.briefready.repository.UserRepository;
import com.briefready.security.CurrentUser;
import com.briefready.service.ProjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class RequestAnalyzerTest {

    private QuoteLocator quoteLocator;
    private RequestAnalyzer analyzer;
    private ProjectService projectService;

    @BeforeEach
    void setUp() {
        quoteLocator = new QuoteLocator();
        JsonMapper mapper = JsonMapper.builder().build();
        analyzer = new RequestAnalyzer(
                new TextNormalizer(),
                new SentenceSplitter(),
                quoteLocator,
                new VagueTermDetector(mapper, quoteLocator),
                new PageCountExtractor(quoteLocator),
                new FeatureExtractor(quoteLocator),
                new DeadlineExtractor(quoteLocator),
                new ResponsibilityExtractor(quoteLocator),
                new ConstraintExtractor(quoteLocator),
                new GeneralCategoryExtractor(quoteLocator),
                new DeliverableExtractor(),
                new GapDetector(),
                new QuestionGenerator(),
                new BriefComposer()
        );
        projectService = new ProjectService(
                mock(ProjectRepository.class),
                mock(UserRepository.class),
                analyzer,
                new ReviewMapper(mapper),
                mock(CurrentUser.class)
        );
    }

    @Test
    void workedExample_buildModernWebsiteQuickly() {
        String input = "Build a modern website quickly";
        AnalysisResult result = analyzer.analyze(input, null);

        Map<Category, AnalyzedItem> byCategory = indexSingleByCategory(result.items());
        assertThat(byCategory.get(Category.PROJECT_TYPE).status()).isEqualTo(ItemStatus.CONFIRMED);
        assertThat(byCategory.get(Category.PROJECT_TYPE).sourceQuote()).isEqualTo("website");

        assertThat(byCategory.get(Category.DESIGN_BRANDING).status()).isEqualTo(ItemStatus.UNCLEAR);
        assertThat(byCategory.get(Category.DESIGN_BRANDING).sourceQuote()).isEqualTo("modern");

        assertThat(byCategory.get(Category.DEADLINE).status()).isEqualTo(ItemStatus.UNCLEAR);
        assertThat(byCategory.get(Category.DEADLINE).sourceQuote()).isEqualTo("quickly");

        assertThat(byCategory.get(Category.PAGES_SCOPE).status()).isEqualTo(ItemStatus.MISSING);
        assertThat(byCategory.get(Category.FEATURES).status()).isEqualTo(ItemStatus.MISSING);
        assertThat(byCategory.get(Category.CONTENT_OWNERSHIP).status()).isEqualTo(ItemStatus.MISSING);
        assertThat(byCategory.get(Category.BUDGET).status()).isEqualTo(ItemStatus.MISSING);
        assertThat(byCategory.get(Category.ACCEPTANCE_CRITERIA).status()).isEqualTo(ItemStatus.MISSING);

        assertThat(result.vagueTerms()).extracting(AnalysisModels.AnalyzedVagueTerm::term)
                .containsExactlyInAnyOrder("modern", "quickly");

        for (BriefFieldResponse field : result.brief().fields()) {
            if ("projectType".equals(field.key())) {
                assertThat(field.status()).isEqualTo(BriefFieldStatus.CONFIRMED);
                assertThat(field.value()).isEqualTo("website");
            } else {
                assertThat(field.status()).isEqualTo(BriefFieldStatus.TO_BE_CONFIRMED);
                assertThat(field.value()).isEqualTo("To be confirmed");
            }
        }

        assertThat(result.deliverables()).isEmpty();
        assertThat(result.questions().get(0).category()).isEqualTo(Category.PAGES_SCOPE);
        assertThat(result.questions().get(1).category()).isEqualTo(Category.DEADLINE);
        assertAllQuotesMatchExactSubstring(input, result);
    }

    @Test
    void fullySpecifiedRequest_allCoreCategoriesConfirmed() {
        String input = "Build a 5 pages website (Home, About, Services, Pricing, Contact) for local restaurant owners. "
                + "Features include a contact form and booking calendar. "
                + "We will provide the text and photos. "
                + "Use our logo and brand colours. "
                + "Build with WordPress and we already have a domain on AWS. "
                + "Our team will review staging milestones. "
                + "Must work on mobile. "
                + "Launch by 15 March 2027 with a budget of $2,500. "
                + "Done when signed off by the owner.";

        AnalysisResult result = analyzer.analyze(input, "Bistro Site");

        assertThat(result.items()).allMatch(i -> i.status() == ItemStatus.CONFIRMED);
        assertThat(result.vagueTerms()).isEmpty();
        assertThat(result.deliverables()).isNotEmpty();
        assertThat(result.brief().fields()).allMatch(f -> f.status() == BriefFieldStatus.CONFIRMED);
        assertAllQuotesMatchExactSubstring(input, result);
    }

    @Test
    void negations_classifiedAsConstraintsNotFeatures() {
        String input = "Build a website with 4 pages, no login needed, without payments, and doesn't need a blog.";
        AnalysisResult result = analyzer.analyze(input, null);

        List<AnalyzedItem> features = result.items().stream()
                .filter(i -> i.category() == Category.FEATURES)
                .toList();
        assertThat(features).hasSize(1);
        assertThat(features.get(0).status()).isEqualTo(ItemStatus.MISSING);

        List<AnalyzedItem> constraints = result.items().stream()
                .filter(i -> i.category() == Category.CONSTRAINTS)
                .toList();
        assertThat(constraints).hasSize(3);
        assertThat(constraints).allMatch(c -> c.status() == ItemStatus.CONFIRMED);
        assertAllQuotesMatchExactSubstring(input, result);
    }

    @Test
    void conflictingStatements_downgradedToUnclear() {
        String input = "Build a 3 pages website, and also add a blog and gallery and shop and booking.";
        AnalysisResult result = analyzer.analyze(input, null);

        AnalyzedItem scope = indexSingleByCategory(result.items()).get(Category.PAGES_SCOPE);
        assertThat(scope.status()).isEqualTo(ItemStatus.UNCLEAR);
        assertThat(scope.detail()).contains("3 pages").contains("blog").contains("gallery").contains("shop");
        assertAllQuotesMatchExactSubstring(input, result);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Launch website by 15 March 2027",
            "Deliver website on 15/03/2027",
            "Build website in 3 weeks",
            "Website ready by end of January"
    })
    void explicitDateFormats_allConfirmed(String input) {
        AnalysisResult result = analyzer.analyze(input, null);
        AnalyzedItem deadline = indexSingleByCategory(result.items()).get(Category.DEADLINE);
        assertThat(deadline.status()).isEqualTo(ItemStatus.CONFIRMED);
        assertAllQuotesMatchExactSubstring(input, result);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Website with budget ₹50,000",
            "Website with budget $2,500",
            "Website with budget €1,200",
            "Website with budget of 50k"
    })
    void currencyFormats_allConfirmed(String input) {
        AnalysisResult result = analyzer.analyze(input, null);
        AnalyzedItem budget = indexSingleByCategory(result.items()).get(Category.BUDGET);
        assertThat(budget.status()).isEqualTo(ItemStatus.CONFIRMED);
        assertAllQuotesMatchExactSubstring(input, result);
    }

    @Test
    void vagueWordFalsePositives_breakfastDoesNotMatchFast() {
        String input = "Build a website for a local breakfast cafe.";
        AnalysisResult result = analyzer.analyze(input, null);

        assertThat(result.vagueTerms()).extracting(AnalysisModels.AnalyzedVagueTerm::term)
                .doesNotContain("fast");
        assertThat(indexSingleByCategory(result.items()).get(Category.DEADLINE).status())
                .isEqualTo(ItemStatus.MISSING);
    }

    @Test
    void emptyAndWhitespaceInputRejected() {
        assertThatThrownBy(() -> projectService.analyzePreview("   \n\t   ", false))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> projectService.analyzePreview("too short", false))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void maxLength20000Accepted_and20001Rejected() {
        String maxInput = "Build a website. " + "x".repeat(20000 - "Build a website. ".length());
        assertThat(maxInput).hasSize(20000);
        ReviewResponse ok = projectService.analyzePreview(maxInput, false);
        assertThat(ok.originalRequest()).hasSize(20000);

        String overLimit = maxInput + "y";
        assertThatThrownBy(() -> projectService.analyzePreview(overLimit, false))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void nonAsciiHindiAndEmoji_offsetsRemainExact() {
        String input = "🚀 Build a website in Hindi and English by 15 March 2027 for हिंदी users.";
        AnalysisResult result = analyzer.analyze(input, null);

        assertAllQuotesMatchExactSubstring(input, result);
        assertThat(indexSingleByCategory(result.items()).get(Category.DEADLINE).sourceQuote())
                .isEqualTo("by 15 March 2027");
    }

    @Test
    void htmlAndScriptTags_preservedAsPlainTextWithoutCorruptingOffsets() {
        String input = "<script>alert('xss')</script> Build a modern website by 15 March 2027.";
        AnalysisResult result = analyzer.analyze(input, null);

        assertThat(result.originalRequest()).isEqualTo(input);
        assertThat(indexSingleByCategory(result.items()).get(Category.PROJECT_TYPE).sourceQuote())
                .isEqualTo("website");
        assertAllQuotesMatchExactSubstring(input, result);
    }

    @Test
    void quoteLocator_downgradesUnverifiableQuoteToUnclear() {
        String original = "Build a website";
        AnalyzedItem forged = new AnalyzedItem(
                Category.PROJECT_TYPE,
                "Project type",
                ItemStatus.CONFIRMED,
                "Invented quote",
                "mobile app",
                0,
                10
        );

        AnalyzedItem verified = quoteLocator.verifyOrDowngrade(original, forged);
        assertThat(verified.status()).isEqualTo(ItemStatus.UNCLEAR);
        assertThat(verified.sourceQuote()).isNull();
        assertThat(verified.startIndex()).isNull();
        assertThat(verified.endIndex()).isNull();
    }

    @Test
    void briefNeverContainsUnconfirmedValues_andDeliverablesOnlyFromConfirmed() {
        String input = "Build a modern website quickly with affordable pricing and basic features.";
        AnalysisResult result = analyzer.analyze(input, "Client Brief");

        assertThat(result.deliverables()).isEmpty();
        assertThat(result.brief().content())
                .doesNotContain("affordable")
                .doesNotContain("modern")
                .doesNotContain("basic");
        assertThat(result.brief().fields().stream()
                .filter(f -> !"projectType".equals(f.key()))
                .map(BriefFieldResponse::value))
                .containsOnly("To be confirmed");
    }

    @Test
    void questionsCappedAtSevenByDefault_andSortedByPriority_andAllReturnsFullList() {
        String input = "Build a modern website quickly";
        ReviewResponse defaultPreview = projectService.analyzePreview(input, false);
        ReviewResponse fullPreview = projectService.analyzePreview(input, true);

        assertThat(defaultPreview.questions()).hasSize(7);
        assertThat(fullPreview.questions().size()).isGreaterThan(7);

        List<Integer> priorities = defaultPreview.questions().stream()
                .map(q -> q.priority())
                .toList();
        assertThat(priorities).isSorted();
        assertThat(priorities.get(0)).isEqualTo(1);
    }

    @Test
    void quotesPreserveOriginalCasing() {
        String input = "Build a WORDPRESS Website with a Contact Form.";
        AnalysisResult result = analyzer.analyze(input, null);

        Map<Category, AnalyzedItem> byCategory = indexSingleByCategory(result.items());
        assertThat(byCategory.get(Category.PLATFORM_TECH).sourceQuote()).isEqualTo("WORDPRESS");
        assertThat(byCategory.get(Category.PROJECT_TYPE).sourceQuote()).isEqualTo("Website");
        assertThat(byCategory.get(Category.FEATURES).sourceQuote()).isEqualTo("Contact Form");
        assertAllQuotesMatchExactSubstring(input, result);
    }

    private Map<Category, AnalyzedItem> indexSingleByCategory(List<AnalyzedItem> items) {
        return items.stream().collect(Collectors.toMap(
                AnalyzedItem::category,
                i -> i,
                (first, second) -> first
        ));
    }

    private void assertAllQuotesMatchExactSubstring(String original, AnalysisResult result) {
        for (AnalyzedItem item : result.items()) {
            if (item.sourceQuote() != null) {
                assertThat(item.startIndex()).isNotNull();
                assertThat(item.endIndex()).isNotNull();
                assertThat(original.substring(item.startIndex(), item.endIndex())).isEqualTo(item.sourceQuote());
            }
        }
        for (AnalysisModels.AnalyzedVagueTerm flag : result.vagueTerms()) {
            assertThat(original.substring(flag.startIndex(), flag.endIndex())).isEqualTo(flag.quote());
        }
    }
}
