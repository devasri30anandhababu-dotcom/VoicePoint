package com.voicepoint.repository;

import com.voicepoint.entity.FeedbackCampaign;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface FeedbackCampaignRepository extends JpaRepository<FeedbackCampaign, Long> {
    @Query("""
        SELECT c FROM FeedbackCampaign c
        JOIN FETCH c.department
        JOIN FETCH c.category
        JOIN FETCH c.feedbackType
        JOIN FETCH c.createdBy
        ORDER BY c.dueAt DESC
        """)
    List<FeedbackCampaign> findAllWithDetails();

    @Query("""
        SELECT c FROM FeedbackCampaign c
        JOIN FETCH c.department
        JOIN FETCH c.category
        JOIN FETCH c.feedbackType
        JOIN FETCH c.createdBy
        WHERE c.createdBy.id = :userId
        ORDER BY c.dueAt DESC
        """)
    List<FeedbackCampaign> findByCreatorWithDetails(@Param("userId") Long userId);

    @Query("""
        SELECT c FROM FeedbackCampaign c
        JOIN FETCH c.department
        JOIN FETCH c.category
        JOIN FETCH c.feedbackType
        JOIN FETCH c.createdBy
        WHERE c.active = true
          AND (:departmentId IS NULL OR c.department.id = :departmentId)
        ORDER BY c.dueAt ASC
        """)
    List<FeedbackCampaign> findActiveForDepartment(@Param("departmentId") Long departmentId);

    boolean existsByTitleIgnoreCase(String title);
}
