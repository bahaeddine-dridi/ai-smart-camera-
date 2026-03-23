package com.farm.management.dto;

public record AIFaceResult(
        String employeeId,
        Double confidence,
        String cameraId,
        String timestamp
) {
}
