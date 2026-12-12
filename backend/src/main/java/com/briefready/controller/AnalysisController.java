package com.briefready.controller;

import com.briefready.dto.request.AnalyzeRequest;
import com.briefready.dto.response.ReviewResponse;
import com.briefready.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AnalysisController {

    private final ProjectService projectService;

    public AnalysisController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping("/analyze")
    public ReviewResponse analyzePreview(
            @Valid @RequestBody AnalyzeRequest request,
            @RequestParam(name = "all", defaultValue = "false") boolean includeAllQuestions
    ) {
        return projectService.analyzePreview(request.originalRequest(), includeAllQuestions);
    }
}
