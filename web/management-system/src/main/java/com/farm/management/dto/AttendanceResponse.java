package com.farm.management.dto;

import com.farm.management.entity.enums.AttendanceStatus;
import java.time.LocalDateTime;

public record AttendanceResponse(
        Long id,
        Long employeeId,
        String employeeName,
        String cameraId,
        LocalDateTime timestamp,
        AttendanceStatus status
) {
}
