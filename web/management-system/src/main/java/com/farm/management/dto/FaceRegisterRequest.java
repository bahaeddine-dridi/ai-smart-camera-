package com.farm.management.dto;

import jakarta.validation.constraints.NotBlank;

public record FaceRegisterRequest(
        @NotBlank String employeeId,
        @NotBlank String cameraId,
        String timestamp,
        @NotBlank String imageBase64
) {
}
