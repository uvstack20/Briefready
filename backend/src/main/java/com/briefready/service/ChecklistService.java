package com.briefready.service;

import com.briefready.dto.request.CreateDeliverableRequest;
import com.briefready.dto.request.UpdateDeliverableRequest;
import com.briefready.dto.response.DeliverableResponse;
import com.briefready.entity.Deliverable;
import com.briefready.entity.Project;
import com.briefready.enums.DeliverableSource;
import com.briefready.exception.InvalidRequestException;
import com.briefready.exception.ResourceNotFoundException;
import com.briefready.mapper.ReviewMapper;
import com.briefready.repository.DeliverableRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChecklistService {

    private final ProjectService projectService;
    private final DeliverableRepository deliverableRepository;
    private final ReviewMapper reviewMapper;

    public ChecklistService(
            ProjectService projectService,
            DeliverableRepository deliverableRepository,
            ReviewMapper reviewMapper
    ) {
        this.projectService = projectService;
        this.deliverableRepository = deliverableRepository;
        this.reviewMapper = reviewMapper;
    }

    @Transactional
    public DeliverableResponse addDeliverable(Long projectId, CreateDeliverableRequest request) {
        Project project = projectService.findProjectOrThrow(projectId);

        int nextOrder = project.getDeliverables().stream()
                .mapToInt(Deliverable::getSortOrder)
                .max()
                .orElse(-1) + 1;

        Deliverable deliverable = new Deliverable();
        deliverable.setProject(project);
        deliverable.setItemText(request.text().trim());
        deliverable.setSourceQuote(null);
        deliverable.setSource(DeliverableSource.USER);
        deliverable.setComplete(false);
        deliverable.setSortOrder(nextOrder);

        Deliverable saved = deliverableRepository.save(deliverable);
        return reviewMapper.toDeliverableResponse(saved);
    }

    @Transactional
    public DeliverableResponse updateDeliverable(Long projectId, Long deliverableId, UpdateDeliverableRequest request) {
        projectService.findProjectOrThrow(projectId);

        Deliverable deliverable = deliverableRepository.findByIdAndProjectId(deliverableId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Deliverable " + deliverableId + " not found for project " + projectId));

        if (request.text() != null) {
            String trimmed = request.text().trim();
            if (trimmed.isEmpty()) {
                throw new InvalidRequestException("Deliverable text must not be blank");
            }
            deliverable.setItemText(trimmed);
        }
        if (request.complete() != null) {
            deliverable.setComplete(request.complete());
        }

        Deliverable saved = deliverableRepository.save(deliverable);
        return reviewMapper.toDeliverableResponse(saved);
    }
}
