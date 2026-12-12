package com.briefready.mapper;

import com.briefready.analysis.AnalysisModels.AnalysisResult;
import com.briefready.analysis.AnalysisModels.AnalyzedDeliverable;
import com.briefready.analysis.AnalysisModels.AnalyzedItem;
import com.briefready.analysis.AnalysisModels.AnalyzedQuestion;
import com.briefready.analysis.AnalysisModels.AnalyzedVagueTerm;
import com.briefready.dto.response.BriefFieldResponse;
import com.briefready.dto.response.BriefResponse;
import com.briefready.dto.response.ClientQuestionResponse;
import com.briefready.dto.response.DeliverableResponse;
import com.briefready.dto.response.ProjectSummaryResponse;
import com.briefready.dto.response.RequirementItemResponse;
import com.briefready.dto.response.ReviewResponse;
import com.briefready.dto.response.SummaryCountsResponse;
import com.briefready.dto.response.VagueTermResponse;
import com.briefready.entity.Brief;
import com.briefready.entity.ClientQuestion;
import com.briefready.entity.Deliverable;
import com.briefready.entity.Project;
import com.briefready.entity.RequirementItem;
import com.briefready.entity.VagueTermFlag;
import com.briefready.enums.ItemStatus;
import com.briefready.enums.ProjectStatus;
import com.briefready.enums.QuestionStatus;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;

@Component
public class ReviewMapper {

    public static final int DEFAULT_QUESTION_LIMIT = 7;

    private final ObjectMapper objectMapper;

    public ReviewMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ReviewResponse toPreviewResponse(AnalysisResult result, boolean includeAllQuestions) {
        List<RequirementItemResponse> items = result.items().stream()
                .map(i -> new RequirementItemResponse(
                        null, i.category(), i.label(), i.status(), i.detail(),
                        i.sourceQuote(), i.startIndex(), i.endIndex()))
                .toList();

        SummaryCountsResponse summary = countStatuses(
                result.items().stream().map(AnalyzedItem::status).toList()
        );

        List<VagueTermResponse> vagueTerms = result.vagueTerms().stream()
                .map(v -> new VagueTermResponse(v.term(), v.quote(), v.startIndex(), v.endIndex(), v.whyItMatters()))
                .toList();

        Instant now = Instant.now();
        BriefResponse brief = new BriefResponse(
                1,
                false,
                result.brief().content(),
                result.brief().fields(),
                now
        );

        List<DeliverableResponse> deliverables = result.deliverables().stream()
                .map(d -> new DeliverableResponse(
                        null, d.text(), d.sourceQuote(), com.briefready.enums.DeliverableSource.ANALYSIS, false))
                .toList();

        List<AnalyzedQuestion> qSource = includeAllQuestions
                ? result.questions()
                : result.questions().stream().limit(DEFAULT_QUESTION_LIMIT).toList();

        List<ClientQuestionResponse> questions = qSource.stream()
                .map(q -> new ClientQuestionResponse(
                        null, q.priority(), q.category(), q.text(), null, QuestionStatus.OPEN))
                .toList();

        return new ReviewResponse(
                null,
                result.derivedProjectName(),
                ProjectStatus.DRAFT,
                result.originalRequest(),
                now,
                summary,
                items,
                vagueTerms,
                brief,
                deliverables,
                questions
        );
    }

    public ReviewResponse toReviewResponse(Project project, Brief latestBrief, boolean includeAllQuestions) {
        List<RequirementItemResponse> items = project.getRequirementItems().stream()
                .map(this::toRequirementItemResponse)
                .toList();

        SummaryCountsResponse summary = countStatuses(
                project.getRequirementItems().stream().map(RequirementItem::getStatus).toList()
        );

        List<VagueTermResponse> vagueTerms = project.getVagueTermFlags().stream()
                .map(v -> new VagueTermResponse(
                        v.getTerm(), v.getSourceQuote(), v.getStartIndex(), v.getEndIndex(), v.getWhyItMatters()))
                .toList();

        BriefResponse brief = toBriefResponse(latestBrief);

        List<DeliverableResponse> deliverables = project.getDeliverables().stream()
                .map(this::toDeliverableResponse)
                .toList();

        List<ClientQuestion> qEntities = project.getClientQuestions();
        List<ClientQuestionResponse> questions = (includeAllQuestions
                ? qEntities.stream()
                : qEntities.stream().limit(DEFAULT_QUESTION_LIMIT))
                .map(this::toQuestionResponse)
                .toList();

        return new ReviewResponse(
                project.getId(),
                project.getProjectName(),
                project.getStatus(),
                project.getOriginalRequest(),
                project.getUpdatedAt(),
                summary,
                items,
                vagueTerms,
                brief,
                deliverables,
                questions
        );
    }

    public ProjectSummaryResponse toProjectSummary(Project project) {
        SummaryCountsResponse summary = countStatuses(
                project.getRequirementItems().stream().map(RequirementItem::getStatus).toList()
        );
        return new ProjectSummaryResponse(
                project.getId(),
                project.getProjectName(),
                project.getStatus(),
                summary,
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }

    public RequirementItemResponse toRequirementItemResponse(RequirementItem item) {
        return new RequirementItemResponse(
                item.getId(),
                item.getCategory(),
                item.getLabel(),
                item.getStatus(),
                item.getDetail(),
                item.getSourceQuote(),
                item.getStartIndex(),
                item.getEndIndex()
        );
    }

    public BriefResponse toBriefResponse(Brief brief) {
        return new BriefResponse(
                brief.getVersion(),
                brief.isEditedByUser(),
                brief.getContent(),
                deserializeFields(brief.getFieldsJson()),
                brief.getCreatedAt()
        );
    }

    public DeliverableResponse toDeliverableResponse(Deliverable deliverable) {
        return new DeliverableResponse(
                deliverable.getId(),
                deliverable.getItemText(),
                deliverable.getSourceQuote(),
                deliverable.getSource(),
                deliverable.isComplete()
        );
    }

    public ClientQuestionResponse toQuestionResponse(ClientQuestion q) {
        return new ClientQuestionResponse(
                q.getId(),
                q.getPriority(),
                q.getCategory(),
                q.getQuestionText(),
                q.getAnswerText(),
                q.getStatus()
        );
    }

    public String serializeFields(List<BriefFieldResponse> fields) {
        try {
            return objectMapper.writeValueAsString(fields);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Failed to serialize brief fields", ex);
        }
    }

    public List<BriefFieldResponse> deserializeFields(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            tools.jackson.databind.JsonNode node = objectMapper.readTree(json);
            String normalizedJson = node.isString() ? node.asString() : json;
            return objectMapper.readValue(normalizedJson, new TypeReference<>() {});
        } catch (JacksonException ex) {
            throw new IllegalStateException("Failed to deserialize brief fields", ex);
        }
    }

    private SummaryCountsResponse countStatuses(List<ItemStatus> statuses) {
        int confirmed = 0;
        int unclear = 0;
        int missing = 0;
        for (ItemStatus status : statuses) {
            switch (status) {
                case CONFIRMED -> confirmed++;
                case UNCLEAR -> unclear++;
                case MISSING -> missing++;
            }
        }
        return new SummaryCountsResponse(confirmed, unclear, missing);
    }
}
