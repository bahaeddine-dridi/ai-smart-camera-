package com.farm.management.dto;

import java.time.LocalDateTime;

public record ClothesStatsResponse(
        Long id,
        String color,
        Integer count,
        String cameraId,
        LocalDateTime timestamp
) {
}
