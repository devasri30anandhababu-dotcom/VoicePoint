package com.voicepoint.repository;

import com.voicepoint.entity.FeedbackAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface FeedbackAssignmentRepository extends JpaRepository<FeedbackAssignment, Long> {
    Optional<FeedbackAssignment> findByFeedbackIdAndCurrentTrue(Long feedbackId);
    List<FeedbackAssignment> findByFeedbackIdOrderByCreatedAtDesc(Long feedbackId);
    boolean existsByFeedbackIdAndAssignedToUserIdAndCurrentTrue(Long feedbackId, Long userId);

    @Query("""
        SELECT a.assignedToUser.id, a.assignedToUser.fullName, COUNT(a),
               SUM(CASE WHEN a.feedback.status = com.voicepoint.entity.FeedbackStatus.RESOLVED THEN 1 ELSE 0 END)
        FROM FeedbackAssignment a
        WHERE a.current = true
        GROUP BY a.assignedToUser.id, a.assignedToUser.fullName
        """)
    List<Object[]> getStaffPerformanceCounts();
}
