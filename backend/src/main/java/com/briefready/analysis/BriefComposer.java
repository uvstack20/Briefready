package com.briefready.analysis;

import com.briefready.analysis.AnalysisModels.AnalyzedItem;
import com.briefready.analysis.AnalysisModels.AnalyzedQuestion;
import com.briefready.analysis.AnalysisModels.ComposedBrief;
import com.briefready.dto.response.BriefFieldResponse;
import com.briefready.enums.BriefFieldStatus;
import com.briefready.enums.Category;
import com.briefready.enums.ItemStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class BriefComposer {

    public static final String TO_BE_CONFIRMED = "To be confirmed";

    public ComposedBrief compose(
            String projectName,
            List<AnalyzedItem> verifiedItems,
            List<AnalyzedQuestion> questions
    ) {
        Map<Category, List<String>> confirmedByCategory = new EnumMap<>(Category.class);
        for (AnalyzedItem item : verifiedItems) {
            if (item.status() == ItemStatus.CONFIRMED && item.sourceQuote() != null) {
                confirmedByCategory
                        .computeIfAbsent(item.category(), ignored -> new ArrayList<>())
                        .add(item.sourceQuote());
            }
        }

        String projectTypeVal = joinConfirmed(confirmedByCategory.get(Category.PROJECT_TYPE));
        String targetAudienceVal = joinConfirmed(confirmedByCategory.get(Category.TARGET_AUDIENCE));
        String overviewVal = (projectTypeVal != null && targetAudienceVal != null)
                ? projectTypeVal + " — " + targetAudienceVal
                : null;

        String scopeVal = joinConfirmed(confirmedByCategory.get(Category.PAGES_SCOPE));
        String featuresVal = joinConfirmed(confirmedByCategory.get(Category.FEATURES));
        String contentRespVal = joinParts(
                joinConfirmed(confirmedByCategory.get(Category.CONTENT_OWNERSHIP)),
                joinConfirmed(confirmedByCategory.get(Category.RESPONSIBILITIES))
        );
        String designVal = joinConfirmed(confirmedByCategory.get(Category.DESIGN_BRANDING));
        String platformHostVal = joinParts(
                joinConfirmed(confirmedByCategory.get(Category.PLATFORM_TECH)),
                joinConfirmed(confirmedByCategory.get(Category.HOSTING_DOMAIN))
        );
        String timelineVal = joinConfirmed(confirmedByCategory.get(Category.DEADLINE));
        String budgetVal = joinConfirmed(confirmedByCategory.get(Category.BUDGET));
        String constraintsVal = joinConfirmed(confirmedByCategory.get(Category.CONSTRAINTS));
        String definitionOfDoneVal = joinConfirmed(confirmedByCategory.get(Category.ACCEPTANCE_CRITERIA));

        List<BriefFieldResponse> fields = List.of(
                toField("overview", "Project overview", overviewVal),
                toField("projectType", "Project type", projectTypeVal),
                toField("scopePages", "Scope & pages", scopeVal),
                toField("features", "Features", featuresVal),
                toField("contentResponsibilities", "Content & responsibilities", contentRespVal),
                toField("designBranding", "Design & branding", designVal),
                toField("platformHosting", "Platform & hosting", platformHostVal),
                toField("timeline", "Timeline", timelineVal),
                toField("budget", "Budget", budgetVal),
                toField("constraints", "Constraints", constraintsVal),
                toField("definitionOfDone", "Definition of done", definitionOfDoneVal)
        );

        String markdown = buildMarkdown(projectName, fields, questions);
        return new ComposedBrief(markdown, fields);
    }

    public String buildMarkdown(
            String projectName,
            List<BriefFieldResponse> fields,
            List<AnalyzedQuestion> questions
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Project Brief: ").append(projectName).append("\n\n");
        for (BriefFieldResponse field : fields) {
            sb.append("## ").append(field.label()).append("\n");
            sb.append(field.value()).append("\n\n");
        }
        sb.append("## Open questions\n");
        if (questions == null || questions.isEmpty()) {
            sb.append("No open questions.\n");
        } else {
            int limit = Math.min(7, questions.size());
            for (int i = 0; i < limit; i++) {
                sb.append(i + 1).append(". ").append(questions.get(i).text()).append("\n");
            }
        }
        return sb.toString().trim();
    }

    private BriefFieldResponse toField(String key, String label, String confirmedValue) {
        if (confirmedValue == null || confirmedValue.isBlank() || TO_BE_CONFIRMED.equals(confirmedValue)) {
            return new BriefFieldResponse(key, label, TO_BE_CONFIRMED, BriefFieldStatus.TO_BE_CONFIRMED);
        }
        return new BriefFieldResponse(key, label, confirmedValue, BriefFieldStatus.CONFIRMED);
    }

    private String joinConfirmed(List<String> quotes) {
        if (quotes == null || quotes.isEmpty()) {
            return null;
        }
        return quotes.stream().distinct().collect(Collectors.joining("; "));
    }

    private String joinParts(String first, String second) {
        if (first != null && second != null) {
            return first + "; " + second;
        }
        return first != null ? first : second;
    }
}
