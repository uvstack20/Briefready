package com.briefready.controller;

import com.briefready.dto.response.*;
import com.briefready.enums.*;
import com.briefready.exception.ResourceNotFoundException;
import com.briefready.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({AnalysisController.class, ProjectController.class})
@AutoConfigureMockMvc(addFilters = false)
class ProjectControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;
    @MockitoBean
    private BriefService briefService;
    @MockitoBean
    private ChecklistService checklistService;
    @MockitoBean
    private QuestionService questionService;
    @MockitoBean
    private ExportService exportService;
    @MockitoBean
    private AuthService authService;

    @Test
    void postAnalyze_returns200() throws Exception {
        when(projectService.analyzePreview(anyString(), eq(false))).thenReturn(sampleReview(null));

        mockMvc.perform(post("/api/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalRequest\":\"Build a modern website quickly\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").doesNotExist())
                .andExpect(jsonPath("$.summary.confirmed").value(1));
    }

    @Test
    void postAnalyze_tooShort_returns400ApiError() throws Exception {
        mockMvc.perform(post("/api/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalRequest\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.path").value("/api/analyze"))
                .andExpect(jsonPath("$.fieldErrors.originalRequest").exists());
    }

    @Test
    void postAnalyze_malformedJson_returns400ApiError() throws Exception {
        mockMvc.perform(post("/api/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"));
    }

    @Test
    void postProjects_returns201AndLocation() throws Exception {
        when(projectService.createProject(any(), eq(false))).thenReturn(sampleReview(12L));

        mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectName\":\"Modern website\",\"originalRequest\":\"Build a modern website quickly\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/projects/12"))
                .andExpect(jsonPath("$.projectId").value(12));
    }

    @Test
    void getProjects_returnsPagedList() throws Exception {
        ProjectSummaryResponse summary = new ProjectSummaryResponse(
                12L, "Modern website", ProjectStatus.DRAFT,
                new SummaryCountsResponse(1, 2, 9), Instant.now(), Instant.now()
        );
        when(projectService.listProjects(0, 20))
                .thenReturn(new PagedProjectsResponse(List.of(summary), 0, 20, 1, 1, true));

        mockMvc.perform(get("/api/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(12))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void getProject_missing_returns404ApiError() throws Exception {
        when(projectService.getProject(999L, false))
                .thenThrow(new ResourceNotFoundException("Project not found with id 999"));

        mockMvc.perform(get("/api/projects/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Project not found with id 999"));
    }

    @Test
    void putProject_returns200() throws Exception {
        ProjectSummaryResponse updated = new ProjectSummaryResponse(
                12L, "Renamed", ProjectStatus.IN_REVIEW,
                new SummaryCountsResponse(1, 2, 9), Instant.now(), Instant.now()
        );
        when(projectService.updateProject(eq(12L), any())).thenReturn(updated);

        mockMvc.perform(put("/api/projects/12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectName\":\"Renamed\",\"status\":\"IN_REVIEW\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectName").value("Renamed"))
                .andExpect(jsonPath("$.status").value("IN_REVIEW"));
    }

    @Test
    void deleteProject_returns204_andMissingReturns404() throws Exception {
        doNothing().when(projectService).deleteProject(12L);
        mockMvc.perform(delete("/api/projects/12"))
                .andExpect(status().isNoContent());

        doThrow(new ResourceNotFoundException("Project not found with id 404")).when(projectService).deleteProject(404L);
        mockMvc.perform(delete("/api/projects/404"))
                .andExpect(status().isNotFound());
    }

    @Test
    void reanalyzeAndBriefAndDeliverablesAndQuestionsAndExport_returnExpectedStatuses() throws Exception {
        when(projectService.reanalyzeProject(12L, false)).thenReturn(sampleReview(12L));
        mockMvc.perform(post("/api/projects/12/reanalyze"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(12));

        BriefResponse briefV2 = new BriefResponse(
                2, true, "# Updated Brief",
                List.of(new BriefFieldResponse("timeline", "Timeline", "15 March 2027", BriefFieldStatus.CONFIRMED)),
                Instant.now()
        );
        when(briefService.saveNewVersion(eq(12L), any())).thenReturn(briefV2);
        mockMvc.perform(put("/api/projects/12/brief")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"# Updated Brief\",\"fields\":[{\"key\":\"timeline\",\"label\":\"Timeline\",\"value\":\"15 March 2027\",\"status\":\"CONFIRMED\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.editedByUser").value(true));

        when(briefService.getVersionHistory(12L)).thenReturn(List.of(briefV2));
        mockMvc.perform(get("/api/projects/12/briefs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].version").value(2));

        DeliverableResponse del = new DeliverableResponse(3L, "Contact form", null, DeliverableSource.USER, true);
        when(checklistService.addDeliverable(eq(12L), any())).thenReturn(del);
        mockMvc.perform(post("/api/projects/12/deliverables")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Contact form\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.source").value("USER"));

        when(checklistService.updateDeliverable(eq(12L), eq(3L), any())).thenReturn(del);
        mockMvc.perform(patch("/api/projects/12/deliverables/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"complete\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.complete").value(true));

        ClientQuestionResponse q = new ClientQuestionResponse(
                7L, 1, Category.DEADLINE, "Target launch date?", "15 March 2027", QuestionStatus.ANSWERED
        );
        when(questionService.updateQuestion(eq(12L), eq(7L), any())).thenReturn(q);
        mockMvc.perform(patch("/api/projects/12/questions/7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"15 March 2027\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ANSWERED"));

        when(exportService.exportProject(12L, "markdown")).thenReturn("# Project Brief\n");
        mockMvc.perform(get("/api/projects/12/export?format=markdown"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/markdown"))
                .andExpect(content().string("# Project Brief\n"));
    }

    private ReviewResponse sampleReview(Long projectId) {
        return new ReviewResponse(
                projectId,
                "Modern website",
                ProjectStatus.DRAFT,
                "Build a modern website quickly",
                Instant.now(),
                new SummaryCountsResponse(1, 2, 9),
                List.of(new RequirementItemResponse(
                        1L, Category.DEADLINE, "Deadline", ItemStatus.UNCLEAR,
                        "\"quickly\" does not give a date.", "quickly", 23, 30)),
                List.of(new VagueTermResponse(
                        "modern", "a modern website", 6, 22, "Clarify style.")),
                new BriefResponse(
                        1, false, "# Project Brief",
                        List.of(new BriefFieldResponse("timeline", "Timeline", "To be confirmed", BriefFieldStatus.TO_BE_CONFIRMED)),
                        Instant.now()),
                List.of(),
                List.of(new ClientQuestionResponse(
                        7L, 1, Category.PAGES_SCOPE, "Which pages do you need?", null, QuestionStatus.OPEN))
        );
    }
}
