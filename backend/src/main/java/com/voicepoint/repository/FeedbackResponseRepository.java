package com.voicepoint.repository;

import com.voicepoint.entity.FeedbackResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FeedbackResponseRepository extends JpaRepository<FeedbackResponse, Long> {
    List<FeedbackResponse> findByFeedbackIdAndInternalNoteFalseOrderByCreatedAtAsc(Long feedbackId);
    List<FeedbackResponse> findByFeedbackIdOrderByCreatedAtAsc(Long feedbackId);
}
