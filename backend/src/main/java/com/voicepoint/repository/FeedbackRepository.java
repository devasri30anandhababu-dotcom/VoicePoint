package com.voicepoint.repository;

import com.voicepoint.entity.Feedback;
import com.voicepoint.entity.FeedbackStatus;
import com.voicepoint.entity.Priority;
import com.voicepoint.entity.SubmissionMode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    Optional<Feedback> findByTrackingCode(String trackingCode);

    Optional<Feedback> findFirstByCampaignIdAndSubmittedByUserId(Long campaignId, Long userId);

    List<Feedback> findBySubmittedByUserIdAndCampaignIsNotNull(Long userId);

    List<Feedback> findByCampaignId(Long campaignId);

    long countByCampaignId(Long campaignId);

    List<Feedback> findBySubmittedByUserIdOrderByCreatedAtDesc(Long userId);

    Page<Feedback> findBySubmittedByUserId(Long userId, Pageable pageable);

    long countBySubmittedByUserId(Long userId);

    long countBySubmittedByUserIdAndStatus(Long userId, FeedbackStatus status);

    long countByStatus(FeedbackStatus status);

    long countByPriority(Priority priority);

    long countBySubmissionMode(SubmissionMode mode);

    /**
     * Strictly enforces privacy at query level for STAFF:
     * - NEVER returns CONFIDENTIAL or ADMIN_ONLY records.
     * - Returns items currently assigned to the staff member, OR
     * - Items targeting this staff member with SPECIFIC_STAFF_ONLY visibility, OR
     * - DEPARTMENT_ONLY items in the staff member's department when authorized.
     */
    @Query("""
        SELECT DISTINCT f FROM Feedback f
        WHERE f.submissionMode <> com.voicepoint.entity.SubmissionMode.CONFIDENTIAL
          AND f.visibility <> com.voicepoint.entity.Visibility.ADMIN_ONLY
          AND (
              EXISTS (
                  SELECT a.id FROM FeedbackAssignment a
                  WHERE a.feedback.id = f.id AND a.assignedToUser.id = :staffUserId AND a.current = true
              )
              OR (f.visibility = com.voicepoint.entity.Visibility.SPECIFIC_STAFF_ONLY AND f.targetStaffUser.id = :staffUserId)
              OR (:canViewDept = true AND f.visibility = com.voicepoint.entity.Visibility.DEPARTMENT_ONLY AND f.department.id = :departmentId)
          )
          AND (:status IS NULL OR f.status = :status)
          AND (:priority IS NULL OR f.priority = :priority)
          AND (:search IS NULL OR LOWER(f.title) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(f.description) LIKE LOWER(CONCAT('%', :search, '%')))
        """)
    Page<Feedback> findAccessibleForStaff(
            @Param("staffUserId") Long staffUserId,
            @Param("departmentId") Long departmentId,
            @Param("canViewDept") boolean canViewDept,
            @Param("status") FeedbackStatus status,
            @Param("priority") Priority priority,
            @Param("search") String search,
            Pageable pageable
    );

    @Query("""
        SELECT f FROM Feedback f
        WHERE (:status IS NULL OR f.status = :status)
          AND (:priority IS NULL OR f.priority = :priority)
          AND (:mode IS NULL OR f.submissionMode = :mode)
          AND (:departmentId IS NULL OR f.department.id = :departmentId)
          AND (:categoryId IS NULL OR f.category.id = :categoryId)
          AND (:search IS NULL OR LOWER(f.title) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(f.description) LIKE LOWER(CONCAT('%', :search, '%')))
        """)
    Page<Feedback> findAllFiltered(
            @Param("status") FeedbackStatus status,
            @Param("priority") Priority priority,
            @Param("mode") SubmissionMode mode,
            @Param("departmentId") Long departmentId,
            @Param("categoryId") Long categoryId,
            @Param("search") String search,
            Pageable pageable
    );

    @Query("SELECT f.category.name, COUNT(f) FROM Feedback f GROUP BY f.category.name ORDER BY COUNT(f) DESC")
    List<Object[]> countByCategory();

    @Query("SELECT f.status, COUNT(f) FROM Feedback f GROUP BY f.status")
    List<Object[]> countGroupedByStatus();

    @Query("SELECT f FROM Feedback f WHERE f.resolvedAt IS NOT NULL")
    List<Feedback> findAllResolved();
}
