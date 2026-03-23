package com.farm.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record ClothesStatsRequest(
        @NotBlank String color,
        @NotNull Integer count,
        @NotBlank String cameraId,
        @NotNull LocalDateTime timestamp
) {
}
