package com.farm.management.dto;

import java.util.Map;

public record DashboardStatsResponse(
        long totalEmployees,
        long totalPresent,
        long totalCameras,
        Map<String, Long> colorStats
) {
}
