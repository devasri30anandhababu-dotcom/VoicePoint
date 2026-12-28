package com.voicepoint.service;

import com.voicepoint.dto.FeedbackDtos.*;
import com.voicepoint.entity.*;
import com.voicepoint.repository.*;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FeedbackMapper {
    private final FeedbackAssignmentRepository assignmentRepository;
    private final FeedbackResponseRepository responseRepository;
    private final FeedbackHistoryRepository historyRepository;

    public FeedbackMapper(
            FeedbackAssignmentRepository assignmentRepository,
            FeedbackResponseRepository responseRepository,
            FeedbackHistoryRepository historyRepository
    ) {
        this.assignmentRepository = assignmentRepository;
        this.responseRepository = responseRepository;
        this.historyRepository = historyRepository;
    }

    public FeedbackSummary toSummary(Feedback f, boolean revealSubmitterName) {
        FeedbackAssignment current = assignmentRepository.findByFeedbackIdAndCurrentTrue(f.getId()).orElse(null);
        String submitterDisplay = resolveSubmitterDisplay(f, revealSubmitterName);
        return new FeedbackSummary(
                f.getId(),
                f.getTitle(),
                f.getFeedbackType().getName(),
                f.getCategory().getName(),
                f.getDepartment().getId(),
                f.getDepartment().getName(),
                f.getSubmissionMode(),
                f.getVisibility(),
                f.getStatus(),
                f.getPriority(),
                f.getRating(),
                submitterDisplay,
                current != null ? current.getAssignedToUser().getFullName() : null,
                f.getTargetStaffUser() != null ? f.getTargetStaffUser().getFullName() : null,
                f.getTrackingCode(),
                f.getCreatedAt(),
                f.getUpdatedAt()
        );
    }

    public FeedbackDetail toDetail(Feedback f, boolean revealSubmitterName, boolean includeInternalNotes) {
        FeedbackAssignment current = assignmentRepository.findByFeedbackIdAndCurrentTrue(f.getId()).orElse(null);
        List<FeedbackResponse> rawResponses = includeInternalNotes
                ? responseRepository.findByFeedbackIdOrderByCreatedAtAsc(f.getId())
                : responseRepository.findByFeedbackIdAndInternalNoteFalseOrderByCreatedAtAsc(f.getId());

        List<ResponseItem> responses = rawResponses.stream()
                .map(r -> new ResponseItem(
                        r.getId(),
                        r.getResponderUser().getFullName(),
                        r.getResponderUser().getRole().name(),
                        r.getMessage(),
                        r.isInternalNote(),
                        r.getCreatedAt()
                ))
                .toList();

        List<HistoryItem> history = historyRepository.findByFeedbackIdOrderByCreatedAtDesc(f.getId()).stream()
                .map(h -> new HistoryItem(
                        h.getId(),
                        h.getActorUser() != null ? h.getActorUser().getFullName() : "Anonymous Submitter",
                        h.getAction(),
                        h.getOldValue(),
                        h.getNewValue(),
                        h.getNotes(),
                        h.getCreatedAt()
                ))
                .toList();

        return new FeedbackDetail(
                f.getId(),
                f.getTitle(),
                f.getDescription(),
                f.getFeedbackType().getId(),
                f.getFeedbackType().getName(),
                f.getCategory().getId(),
                f.getCategory().getName(),
                f.getDepartment().getId(),
                f.getDepartment().getName(),
                f.getSubmissionMode(),
                f.getVisibility(),
                f.getStatus(),
                f.getPriority(),
                f.getRating(),
                f.getResolutionNotes(),
                resolveSubmitterDisplay(f, revealSubmitterName),
                f.getTargetStaffUser() != null ? f.getTargetStaffUser().getId() : null,
                f.getTargetStaffUser() != null ? f.getTargetStaffUser().getFullName() : null,
                current != null ? current.getAssignedToUser().getId() : null,
                current != null ? current.getAssignedToUser().getFullName() : null,
                f.getTrackingCode(),
                f.getResolvedAt(),
                f.getCreatedAt(),
                f.getUpdatedAt(),
                responses,
                history
        );
    }

    private String resolveSubmitterDisplay(Feedback f, boolean revealSubmitterName) {
        if (f.getSubmissionMode() == SubmissionMode.ANONYMOUS || f.getSubmittedByUser() == null) {
            return "Anonymous";
        }
        if (f.getSubmissionMode() == SubmissionMode.CONFIDENTIAL && !revealSubmitterName) {
            return "Confidential";
        }
        return revealSubmitterName ? f.getSubmittedByUser().getFullName() : "Protected";
    }
}
