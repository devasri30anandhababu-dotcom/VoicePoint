package com.voicepoint.repository;

import com.voicepoint.entity.FeedbackType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FeedbackTypeRepository extends JpaRepository<FeedbackType, Long> {
    Optional<FeedbackType> findByNameIgnoreCase(String name);
    List<FeedbackType> findByActiveTrueOrderByNameAsc();
    List<FeedbackType> findAllByOrderByNameAsc();
}
