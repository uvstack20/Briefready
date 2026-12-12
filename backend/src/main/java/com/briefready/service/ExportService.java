package com.briefready.service;

import com.briefready.dto.response.BriefFieldResponse;
import com.briefready.entity.Brief;
import com.briefready.entity.ClientQuestion;
import com.briefready.entity.Deliverable;
import com.briefready.entity.Project;
import com.briefready.exception.InvalidRequestException;
import com.briefready.exception.ResourceNotFoundException;
import com.briefready.mapper.ReviewMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ExportService {

    private final ProjectService projectService;
    private final ReviewMapper reviewMapper;

    public ExportService(ProjectService projectService, ReviewMapper reviewMapper) {
        this.projectService = projectService;
        this.reviewMapper = reviewMapper;
    }

    @Transactional(readOnly = true)
    public String exportProject(Long projectId, String format) {
        String normalizedFormat = format == null ? "markdown" : format.trim().toLowerCase();
        if (!"markdown".equals(normalizedFormat) && !"text".equals(normalizedFormat)) {
            throw new InvalidRequestException("format must be 'markdown' or 'text'");
        }

        Project project = projectService.findProjectOrThrow(projectId);
        Brief latestBrief = project.getBriefs().stream()
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Brief not found for project " + projectId));

        List<BriefFieldResponse> fields = reviewMapper.deserializeFields(latestBrief.getFieldsJson());
        List<Deliverable> deliverables = project.getDeliverables();
        List<ClientQuestion> questions = project.getClientQuestions().stream()
                .limit(ReviewMapper.DEFAULT_QUESTION_LIMIT)
                .toList();

        if ("text".equals(normalizedFormat)) {
            return formatPlainText(project, latestBrief, fields, deliverables, questions);
        }
        return formatMarkdown(project, latestBrief, fields, deliverables, questions);
    }

    private String formatMarkdown(
            Project project,
            Brief brief,
            List<BriefFieldResponse> fields,
            List<Deliverable> deliverables,
            List<ClientQuestion> questions
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(project.getProjectName()).append(" (Brief v").append(brief.getVersion()).append(")\n\n");

        if (!brief.getContent().isBlank()) {
            sb.append(brief.getContent().trim()).append("\n\n");
        } else {
            for (BriefFieldResponse field : fields) {
                sb.append("## ").append(field.label()).append("\n")
                        .append(field.value()).append("\n\n");
            }
        }

        sb.append("## Deliverables Checklist\n");
        if (deliverables.isEmpty()) {
            sb.append("- No confirmed deliverables yet — see client questions.\n");
        } else {
            for (Deliverable d : deliverables) {
                sb.append(d.isComplete() ? "- [x] " : "- [ ] ").append(d.getItemText()).append("\n");
            }
        }

        sb.append("\n## Client Clarification Questions\n");
        if (questions.isEmpty()) {
            sb.append("No open questions.\n");
        } else {
            for (int i = 0; i < questions.size(); i++) {
                ClientQuestion q = questions.get(i);
                sb.append(i + 1).append(". [P").append(q.getPriority()).append("] ")
                        .append(q.getQuestionText());
                if (q.getAnswerText() != null && !q.getAnswerText().isBlank()) {
                    sb.append("\n   - Answer: ").append(q.getAnswerText());
                }
                sb.append("\n");
            }
        }
        return sb.toString().trim() + "\n";
    }

    private String formatPlainText(
            Project project,
            Brief brief,
            List<BriefFieldResponse> fields,
            List<Deliverable> deliverables,
            List<ClientQuestion> questions
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("PROJECT BRIEF: ").append(project.getProjectName())
                .append(" (Version ").append(brief.getVersion()).append(")\n")
                .append("==================================================\n\n");

        for (BriefFieldResponse field : fields) {
            sb.append(field.label().toUpperCase()).append(": ").append(field.value()).append("\n");
        }

        sb.append("\nDELIVERABLES CHECKLIST\n----------------------\n");
        if (deliverables.isEmpty()) {
            sb.append("- No confirmed deliverables yet — see client questions.\n");
        } else {
            for (Deliverable d : deliverables) {
                sb.append(d.isComplete() ? "[DONE] " : "[TODO] ").append(d.getItemText()).append("\n");
            }
        }

        sb.append("\nQUESTIONS FOR CLIENT\n--------------------\n");
        if (questions.isEmpty()) {
            sb.append("No open questions.\n");
        } else {
            for (int i = 0; i < questions.size(); i++) {
                ClientQuestion q = questions.get(i);
                sb.append(i + 1).append(". ").append(q.getQuestionText()).append("\n");
                if (q.getAnswerText() != null && !q.getAnswerText().isBlank()) {
                    sb.append("   Answer: ").append(q.getAnswerText()).append("\n");
                }
            }
        }
        return sb.toString().trim() + "\n";
    }
}
