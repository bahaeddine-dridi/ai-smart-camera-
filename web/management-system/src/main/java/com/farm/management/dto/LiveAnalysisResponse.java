package com.farm.management.dto;

public record LiveAnalysisResponse(
        String cameraId,
        String timestamp,
        String employeeId,
        Double confidence,
        String color,
        Integer count,
        String message
) {
}
