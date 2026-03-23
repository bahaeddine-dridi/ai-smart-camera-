package com.farm.management.dto;

import com.farm.management.entity.enums.AttendanceStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record AttendanceRequest(
        @NotNull Long employeeId,
        @NotBlank String cameraId,
        @NotNull LocalDateTime timestamp,
        @NotNull AttendanceStatus status
) {
}
