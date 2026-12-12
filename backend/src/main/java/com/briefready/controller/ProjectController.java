package com.briefready.controller;

import com.briefready.dto.request.CreateDeliverableRequest;
import com.briefready.dto.request.CreateProjectRequest;
import com.briefready.dto.request.UpdateBriefRequest;
import com.briefready.dto.request.UpdateDeliverableRequest;
import com.briefready.dto.request.UpdateProjectRequest;
import com.briefready.dto.request.UpdateQuestionRequest;
import com.briefready.dto.response.BriefResponse;
import com.briefready.dto.response.ClientQuestionResponse;
import com.briefready.dto.response.DeliverableResponse;
import com.briefready.dto.response.PagedProjectsResponse;
import com.briefready.dto.response.ProjectSummaryResponse;
import com.briefready.dto.response.ReviewResponse;
import com.briefready.service.BriefService;
import com.briefready.service.ChecklistService;
import com.briefready.service.ExportService;
import com.briefready.service.ProjectService;
import com.briefready.service.QuestionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private static final MediaType TEXT_MARKDOWN_UTF8 = new MediaType("text", "markdown", StandardCharsets.UTF_8);
    private static final MediaType TEXT_PLAIN_UTF8 = new MediaType("text", "plain", StandardCharsets.UTF_8);

    private final ProjectService projectService;
    private final BriefService briefService;
    private final ChecklistService checklistService;
    private final QuestionService questionService;
    private final ExportService exportService;

    public ProjectController(
            ProjectService projectService,
            BriefService briefService,
            ChecklistService checklistService,
            QuestionService questionService,
            ExportService exportService
    ) {
        this.projectService = projectService;
        this.briefService = briefService;
        this.checklistService = checklistService;
        this.questionService = questionService;
        this.exportService = exportService;
    }

    @PostMapping
    public ResponseEntity<ReviewResponse> createProject(
            @Valid @RequestBody CreateProjectRequest request,
            @RequestParam(name = "all", defaultValue = "false") boolean includeAllQuestions
    ) {
        ReviewResponse created = projectService.createProject(request, includeAllQuestions);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.projectId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public PagedProjectsResponse listProjects(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return projectService.listProjects(page, size);
    }

    @GetMapping("/{id}")
    public ReviewResponse getProject(
            @PathVariable Long id,
            @RequestParam(name = "all", defaultValue = "false") boolean includeAllQuestions
    ) {
        return projectService.getProject(id, includeAllQuestions);
    }

    @PutMapping("/{id}")
    public ProjectSummaryResponse updateProject(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProjectRequest request
    ) {
        return projectService.updateProject(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProject(@PathVariable Long id) {
        projectService.deleteProject(id);
    }

    @PostMapping("/{id}/reanalyze")
    public ReviewResponse reanalyzeProject(
            @PathVariable Long id,
            @RequestParam(name = "all", defaultValue = "false") boolean includeAllQuestions
    ) {
        return projectService.reanalyzeProject(id, includeAllQuestions);
    }

    @PutMapping("/{id}/brief")
    public BriefResponse updateBrief(
            @PathVariable Long id,
            @Valid @RequestBody UpdateBriefRequest request
    ) {
        return briefService.saveNewVersion(id, request);
    }

    @GetMapping("/{id}/briefs")
    public List<BriefResponse> getBriefHistory(@PathVariable Long id) {
        return briefService.getVersionHistory(id);
    }

    @PatchMapping("/{id}/deliverables/{deliverableId}")
    public DeliverableResponse updateDeliverable(
            @PathVariable Long id,
            @PathVariable Long deliverableId,
            @Valid @RequestBody UpdateDeliverableRequest request
    ) {
        return checklistService.updateDeliverable(id, deliverableId, request);
    }

    @PostMapping("/{id}/deliverables")
    @ResponseStatus(HttpStatus.CREATED)
    public DeliverableResponse addDeliverable(
            @PathVariable Long id,
            @Valid @RequestBody CreateDeliverableRequest request
    ) {
        return checklistService.addDeliverable(id, request);
    }

    @PatchMapping("/{id}/questions/{questionId}")
    public ClientQuestionResponse updateQuestion(
            @PathVariable Long id,
            @PathVariable Long questionId,
            @Valid @RequestBody UpdateQuestionRequest request
    ) {
        return questionService.updateQuestion(id, questionId, request);
    }

    @GetMapping("/{id}/export")
    public ResponseEntity<String> exportProject(
            @PathVariable Long id,
            @RequestParam(defaultValue = "markdown") String format
    ) {
        String body = exportService.exportProject(id, format);
        MediaType contentType = "text".equalsIgnoreCase(format) ? TEXT_PLAIN_UTF8 : TEXT_MARKDOWN_UTF8;
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, contentType.toString())
                .body(body);
    }
}
