package com.farm.management.dto;

import jakarta.validation.constraints.NotBlank;

public record AIProcessRequest(
        @NotBlank String cameraId,
        String timestamp,
        String imageBase64
) {
}
