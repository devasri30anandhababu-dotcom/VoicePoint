package com.voicepoint.dto;

import java.util.List;
import java.util.Map;

public record DashboardStatsDto(
        long totalFeedback,
        long newSubmissions,
        long underReview,
        long inProgress,
        long resolved,
        long urgentFeedback,
        long confidentialCount,
        long anonymousCount,
        double averageResolutionHours,
        List<NamedCount> byCategory,
        List<NamedCount> byStatus,
        List<NamedCount> byMonth,
        List<StaffPerformanceItem> staffPerformance,
        Map<String, Long> userSummary
) {
    public record NamedCount(String name, long count) {}
    public record StaffPerformanceItem(Long staffUserId, String staffName, long assignedCount, long resolvedCount) {}
}
