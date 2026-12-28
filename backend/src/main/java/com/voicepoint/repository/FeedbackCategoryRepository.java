package com.voicepoint.repository;

import com.voicepoint.entity.FeedbackCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FeedbackCategoryRepository extends JpaRepository<FeedbackCategory, Long> {
    Optional<FeedbackCategory> findByNameIgnoreCase(String name);
    List<FeedbackCategory> findByActiveTrueOrderByNameAsc();
    List<FeedbackCategory> findAllByOrderByNameAsc();
}
