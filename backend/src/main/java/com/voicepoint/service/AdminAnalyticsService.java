package com.voicepoint.service;

import com.voicepoint.dto.DashboardStatsDto;
import com.voicepoint.dto.DashboardStatsDto.NamedCount;
import com.voicepoint.dto.DashboardStatsDto.StaffPerformanceItem;
import com.voicepoint.entity.Feedback;
import com.voicepoint.entity.FeedbackStatus;
import com.voicepoint.entity.Priority;
import com.voicepoint.entity.SubmissionMode;
import com.voicepoint.repository.FeedbackAssignmentRepository;
import com.voicepoint.repository.FeedbackRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.TextStyle;
import java.util.*;

@Service
public class AdminAnalyticsService {
    private final FeedbackRepository feedbackRepository;
    private final FeedbackAssignmentRepository assignmentRepository;

    public AdminAnalyticsService(
            FeedbackRepository feedbackRepository,
            FeedbackAssignmentRepository assignmentRepository
    ) {
        this.feedbackRepository = feedbackRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @Transactional(readOnly = true)
    public DashboardStatsDto getAdminStats() {
        long total = feedbackRepository.count();
        long submitted = feedbackRepository.countByStatus(FeedbackStatus.SUBMITTED);
        long underReview = feedbackRepository.countByStatus(FeedbackStatus.UNDER_REVIEW);
        long inProgress = feedbackRepository.countByStatus(FeedbackStatus.IN_PROGRESS);
        long resolved = feedbackRepository.countByStatus(FeedbackStatus.RESOLVED);
        long urgent = feedbackRepository.countByPriority(Priority.URGENT);
        long confidential = feedbackRepository.countBySubmissionMode(SubmissionMode.CONFIDENTIAL);
        long anonymous = feedbackRepository.countBySubmissionMode(SubmissionMode.ANONYMOUS);

        List<Feedback> resolvedItems = feedbackRepository.findAllResolved();
        double avgHours = 0.0;
        if (!resolvedItems.isEmpty()) {
            double totalHours = resolvedItems.stream()
                    .mapToDouble(f -> Math.max(0.1, Duration.between(f.getCreatedAt(), f.getResolvedAt()).toMinutes() / 60.0))
                    .sum();
            avgHours = Math.round((totalHours / resolvedItems.size()) * 10.0) / 10.0;
        }

        List<NamedCount> byCategory = feedbackRepository.countByCategory().stream()
                .map(row -> new NamedCount(String.valueOf(row[0]), ((Number) row[1]).longValue()))
                .toList();

        List<NamedCount> byStatus = feedbackRepository.countGroupedByStatus().stream()
                .map(row -> new NamedCount(String.valueOf(row[0]), ((Number) row[1]).longValue()))
                .toList();

        Map<YearMonth, Long> monthly = new LinkedHashMap<>();
        YearMonth now = YearMonth.now(ZoneOffset.UTC);
        for (int i = 5; i >= 0; i--) {
            monthly.put(now.minusMonths(i), 0L);
        }
        for (Feedback f : feedbackRepository.findAll()) {
            YearMonth ym = YearMonth.from(f.getCreatedAt().atZone(ZoneOffset.UTC));
            if (monthly.containsKey(ym)) {
                monthly.put(ym, monthly.get(ym) + 1);
            }
        }
        List<NamedCount> byMonth = monthly.entrySet().stream()
                .map(e -> new NamedCount(
                        e.getKey().getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + e.getKey().getYear(),
                        e.getValue()
                ))
                .toList();

        List<StaffPerformanceItem> staffPerf = assignmentRepository.getStaffPerformanceCounts().stream()
                .map(row -> new StaffPerformanceItem(
                        ((Number) row[0]).longValue(),
                        String.valueOf(row[1]),
                        ((Number) row[2]).longValue(),
                        ((Number) row[3]).longValue()
                ))
                .toList();

        return new DashboardStatsDto(
                total, submitted, underReview, inProgress, resolved, urgent, confidential, anonymous,
                avgHours, byCategory, byStatus, byMonth, staffPerf, null
        );
    }

    @Transactional(readOnly = true)
    public Map<String, Long> getUserCounts(Long userId) {
        Map<String, Long> summary = new LinkedHashMap<>();
        summary.put("total", feedbackRepository.countBySubmittedByUserId(userId));
        summary.put("underReview", feedbackRepository.countBySubmittedByUserIdAndStatus(userId, FeedbackStatus.UNDER_REVIEW));
        summary.put("inProgress", feedbackRepository.countBySubmittedByUserIdAndStatus(userId, FeedbackStatus.IN_PROGRESS));
        summary.put("resolved", feedbackRepository.countBySubmittedByUserIdAndStatus(userId, FeedbackStatus.RESOLVED));
        return summary;
    }
}
