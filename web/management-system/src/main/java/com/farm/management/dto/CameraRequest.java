package com.farm.management.dto;

import com.farm.management.entity.enums.CameraType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CameraRequest(
        @NotNull CameraType type,
        @NotBlank String location
) {
}
