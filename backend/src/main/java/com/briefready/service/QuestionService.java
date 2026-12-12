package com.briefready.service;

import com.briefready.dto.request.UpdateQuestionRequest;
import com.briefready.dto.response.ClientQuestionResponse;
import com.briefready.entity.ClientQuestion;
import com.briefready.enums.QuestionStatus;
import com.briefready.exception.ResourceNotFoundException;
import com.briefready.mapper.ReviewMapper;
import com.briefready.repository.ClientQuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuestionService {

    private final ProjectService projectService;
    private final ClientQuestionRepository questionRepository;
    private final ReviewMapper reviewMapper;

    public QuestionService(
            ProjectService projectService,
            ClientQuestionRepository questionRepository,
            ReviewMapper reviewMapper
    ) {
        this.projectService = projectService;
        this.questionRepository = questionRepository;
        this.reviewMapper = reviewMapper;
    }

    @Transactional
    public ClientQuestionResponse updateQuestion(Long projectId, Long questionId, UpdateQuestionRequest request) {
        projectService.findProjectOrThrow(projectId);

        ClientQuestion question = questionRepository.findByIdAndProjectId(questionId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Question " + questionId + " not found for project " + projectId));

        if (request.answer() != null) {
            String trimmed = request.answer().trim();
            question.setAnswerText(trimmed.isEmpty() ? null : trimmed);
            if (request.status() == null) {
                question.setStatus(trimmed.isEmpty() ? QuestionStatus.OPEN : QuestionStatus.ANSWERED);
            }
        }
        if (request.status() != null) {
            question.setStatus(request.status());
        }

        ClientQuestion saved = questionRepository.save(question);
        return reviewMapper.toQuestionResponse(saved);
    }
}
