package com.briefready.service;

import com.briefready.dto.request.UpdateBriefRequest;
import com.briefready.dto.response.BriefResponse;
import com.briefready.entity.Brief;
import com.briefready.entity.Project;
import com.briefready.mapper.ReviewMapper;
import com.briefready.repository.BriefRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BriefService {

    private final ProjectService projectService;
    private final BriefRepository briefRepository;
    private final ReviewMapper reviewMapper;

    public BriefService(
            ProjectService projectService,
            BriefRepository briefRepository,
            ReviewMapper reviewMapper
    ) {
        this.projectService = projectService;
        this.briefRepository = briefRepository;
        this.reviewMapper = reviewMapper;
    }

    @Transactional
    public BriefResponse saveNewVersion(Long projectId, UpdateBriefRequest request) {
        Project project = projectService.findProjectOrThrow(projectId);

        int nextVersion = briefRepository.findTopByProjectIdOrderByVersionDesc(projectId)
                .map(b -> b.getVersion() + 1)
                .orElse(1);

        Brief newBrief = new Brief();
        newBrief.setProject(project);
        newBrief.setVersion(nextVersion);
        newBrief.setContent(request.content().trim());
        newBrief.setFieldsJson(reviewMapper.serializeFields(request.fields()));
        newBrief.setEditedByUser(true);

        Brief saved = briefRepository.save(newBrief);
        return reviewMapper.toBriefResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<BriefResponse> getVersionHistory(Long projectId) {
        projectService.findProjectOrThrow(projectId);
        return briefRepository.findByProjectIdOrderByVersionDesc(projectId).stream()
                .map(reviewMapper::toBriefResponse)
                .toList();
    }
}
