package com.voicepoint.repository;

import com.voicepoint.entity.FeedbackHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FeedbackHistoryRepository extends JpaRepository<FeedbackHistory, Long> {
    List<FeedbackHistory> findByFeedbackIdOrderByCreatedAtDesc(Long feedbackId);
}
