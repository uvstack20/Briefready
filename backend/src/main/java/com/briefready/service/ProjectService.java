package com.briefready.service;

import com.briefready.analysis.AnalysisModels.AnalysisResult;
import com.briefready.analysis.AnalysisModels.AnalyzedDeliverable;
import com.briefready.analysis.AnalysisModels.AnalyzedItem;
import com.briefready.analysis.AnalysisModels.AnalyzedQuestion;
import com.briefready.analysis.AnalysisModels.AnalyzedVagueTerm;
import com.briefready.analysis.RequestAnalyzer;
import com.briefready.dto.request.CreateProjectRequest;
import com.briefready.dto.request.UpdateProjectRequest;
import com.briefready.dto.response.PagedProjectsResponse;
import com.briefready.dto.response.ProjectSummaryResponse;
import com.briefready.dto.response.ReviewResponse;
import com.briefready.entity.Brief;
import com.briefready.entity.ClientQuestion;
import com.briefready.entity.Deliverable;
import com.briefready.entity.Project;
import com.briefready.entity.RequirementItem;
import com.briefready.entity.VagueTermFlag;
import com.briefready.enums.DeliverableSource;
import com.briefready.enums.ProjectStatus;
import com.briefready.enums.QuestionStatus;
import com.briefready.exception.InvalidRequestException;
import com.briefready.exception.ResourceNotFoundException;
import com.briefready.mapper.ReviewMapper;
import com.briefready.repository.ProjectRepository;
import com.briefready.repository.UserRepository;
import com.briefready.security.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectService {

    private static final int MIN_REQUEST_LENGTH = 10;
    private static final int MAX_REQUEST_LENGTH = 20000;

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final RequestAnalyzer requestAnalyzer;
    private final ReviewMapper reviewMapper;
    private final CurrentUser currentUser;

    public ProjectService(
            ProjectRepository projectRepository,
            UserRepository userRepository,
            RequestAnalyzer requestAnalyzer,
            ReviewMapper reviewMapper,
            CurrentUser currentUser
    ) {
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.requestAnalyzer = requestAnalyzer;
        this.reviewMapper = reviewMapper;
        this.currentUser = currentUser;
    }

    public ReviewResponse analyzePreview(String rawRequest, boolean includeAllQuestions) {
        String trimmed = validateAndTrimRequest(rawRequest);
        AnalysisResult result = requestAnalyzer.analyze(trimmed, null);
        return reviewMapper.toPreviewResponse(result, includeAllQuestions);
    }

    @Transactional
    public ReviewResponse createProject(CreateProjectRequest request, boolean includeAllQuestions) {
        String trimmedRequest = validateAndTrimRequest(request.originalRequest());
        String requestedName = request.projectName() != null ? request.projectName().trim() : null;

        AnalysisResult result = requestAnalyzer.analyze(trimmedRequest, requestedName);

        Project project = new Project();
        project.setProjectName(truncateName(result.derivedProjectName()));
        project.setOriginalRequest(result.originalRequest());
        project.setStatus(ProjectStatus.DRAFT);
        project.setAnalyzerVersion(result.analyzerVersion());
        project.setOwner(userRepository.getReferenceById(currentUser.id()));

        applyAnalysisChildren(project, result, 1, false);

        Project saved = projectRepository.save(project);
        Brief latestBrief = saved.getBriefs().get(0);
        return reviewMapper.toReviewResponse(saved, latestBrief, includeAllQuestions);
    }

    @Transactional(readOnly = true)
    public PagedProjectsResponse listProjects(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        Page<Project> results = projectRepository.findByOwner_IdOrderByCreatedAtDesc(
                currentUser.id(), PageRequest.of(safePage, safeSize));
        List<ProjectSummaryResponse> content = results.getContent().stream()
                .map(reviewMapper::toProjectSummary)
                .toList();
        return new PagedProjectsResponse(
                content,
                results.getNumber(),
                results.getSize(),
                results.getTotalElements(),
                results.getTotalPages(),
                results.isLast()
        );
    }

    @Transactional(readOnly = true)
    public ReviewResponse getProject(Long id, boolean includeAllQuestions) {
        Project project = findProjectOrThrow(id);
        Brief latestBrief = project.getBriefs().stream()
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Brief not found for project " + id));
        return reviewMapper.toReviewResponse(project, latestBrief, includeAllQuestions);
    }

    @Transactional
    public ProjectSummaryResponse updateProject(Long id, UpdateProjectRequest request) {
        Project project = findProjectOrThrow(id);
        if (request.projectName() != null) {
            String trimmedName = request.projectName().trim();
            if (trimmedName.isEmpty()) {
                throw new InvalidRequestException("projectName must not be blank");
            }
            project.setProjectName(truncateName(trimmedName));
        }
        if (request.status() != null) {
            project.setStatus(request.status());
        }
        Project saved = projectRepository.save(project);
        return reviewMapper.toProjectSummary(saved);
    }

    @Transactional
    public void deleteProject(Long id) {
        Project project = findProjectOrThrow(id);
        projectRepository.delete(project);
    }

    @Transactional
    public ReviewResponse reanalyzeProject(Long id, boolean includeAllQuestions) {
        Project project = findProjectOrThrow(id);
        AnalysisResult result = requestAnalyzer.analyze(project.getOriginalRequest(), project.getProjectName());
        project.setAnalyzerVersion(result.analyzerVersion());

        int nextVersion = project.getBriefs().stream()
                .mapToInt(Brief::getVersion)
                .max()
                .orElse(0) + 1;

        project.getRequirementItems().clear();
        project.getVagueTermFlags().clear();
        project.getDeliverables().removeIf(d -> d.getSource() == DeliverableSource.ANALYSIS);
        project.getClientQuestions().clear();

        applyAnalysisChildren(project, result, nextVersion, true);
        Project saved = projectRepository.save(project);
        Brief latestBrief = saved.getBriefs().stream()
                .max(java.util.Comparator.comparingInt(Brief::getVersion))
                .orElseThrow();
        return reviewMapper.toReviewResponse(saved, latestBrief, includeAllQuestions);
    }

    public Project findProjectOrThrow(Long id) {
        return projectRepository.findByIdAndOwner_Id(id, currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id " + id));
    }

    private void applyAnalysisChildren(
            Project project,
            AnalysisResult result,
            int briefVersion,
            boolean preserveUserDeliverablesOrder
    ) {
        int itemOrder = 0;
        for (AnalyzedItem item : result.items()) {
            RequirementItem entity = new RequirementItem();
            entity.setCategory(item.category());
            entity.setLabel(item.label());
            entity.setStatus(item.status());
            entity.setDetail(item.detail());
            entity.setSourceQuote(item.sourceQuote());
            entity.setStartIndex(item.startIndex());
            entity.setEndIndex(item.endIndex());
            entity.setSortOrder(itemOrder++);
            project.addRequirementItem(entity);
        }

        for (AnalyzedVagueTerm flag : result.vagueTerms()) {
            VagueTermFlag entity = new VagueTermFlag();
            entity.setTerm(flag.term());
            entity.setSourceQuote(flag.quote());
            entity.setStartIndex(flag.startIndex());
            entity.setEndIndex(flag.endIndex());
            entity.setWhyItMatters(flag.whyItMatters());
            project.addVagueTermFlag(entity);
        }

        Brief brief = new Brief();
        brief.setVersion(briefVersion);
        brief.setContent(result.brief().content());
        brief.setFieldsJson(reviewMapper.serializeFields(result.brief().fields()));
        brief.setEditedByUser(false);
        project.addBrief(brief);

        int deliverableOrder = preserveUserDeliverablesOrder
                ? project.getDeliverables().stream().mapToInt(Deliverable::getSortOrder).max().orElse(-1) + 1
                : 0;
        for (AnalyzedDeliverable del : result.deliverables()) {
            Deliverable entity = new Deliverable();
            entity.setItemText(del.text());
            entity.setSourceQuote(del.sourceQuote());
            entity.setSource(DeliverableSource.ANALYSIS);
            entity.setComplete(false);
            entity.setSortOrder(deliverableOrder++);
            project.addDeliverable(entity);
        }

        int questionOrder = 0;
        for (AnalyzedQuestion q : result.questions()) {
            ClientQuestion entity = new ClientQuestion();
            entity.setPriority(q.priority());
            entity.setCategory(q.category());
            entity.setQuestionText(q.text());
            entity.setStatus(QuestionStatus.OPEN);
            entity.setSortOrder(questionOrder++);
            project.addClientQuestion(entity);
        }
    }

    private String validateAndTrimRequest(String rawRequest) {
        if (rawRequest == null || rawRequest.isBlank()) {
            throw new InvalidRequestException("originalRequest is required");
        }
        String trimmed = rawRequest.trim();
        if (trimmed.length() < MIN_REQUEST_LENGTH || trimmed.length() > MAX_REQUEST_LENGTH) {
            throw new InvalidRequestException(
                    "originalRequest must be between " + MIN_REQUEST_LENGTH + " and " + MAX_REQUEST_LENGTH + " characters"
            );
        }
        return trimmed;
    }

    private String truncateName(String name) {
        if (name.length() <= 200) {
            return name;
        }
        return name.substring(0, 199) + "…";
    }
}
