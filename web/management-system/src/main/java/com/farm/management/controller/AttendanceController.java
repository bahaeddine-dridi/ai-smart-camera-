package com.farm.management.controller;

import com.farm.management.dto.AttendanceRequest;
import com.farm.management.dto.AttendanceResponse;
import com.farm.management.dto.AIFaceResult;
import com.farm.management.dto.AIProcessRequest;
import com.farm.management.entity.enums.AttendanceStatus;
import com.farm.management.service.AIService;
import com.farm.management.service.AttendanceService;
import jakarta.validation.Valid;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final AIService aiService;

    @PostMapping("/attendance")
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceResponse receiveAttendance(@Valid @RequestBody AttendanceRequest request) {
        return attendanceService.create(request);
    }

    @PostMapping("/attendance/from-ai")
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceResponse receiveAttendanceFromAI(@Valid @RequestBody AIProcessRequest request) {
        AIFaceResult aiResult = aiService.callFaceRecognition(request);
        Long employeeId = parseEmployeeId(aiResult.employeeId());

        AttendanceRequest attendanceRequest = new AttendanceRequest(
                employeeId,
                request.cameraId(),
                parseTimestamp(aiResult.timestamp()),
                AttendanceStatus.IN
        );
        return attendanceService.create(attendanceRequest);
    }

    @GetMapping("/attendance")
    public List<AttendanceResponse> listAttendance(
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) Long employeeId
    ) {
        return attendanceService.findAll(date, employeeId);
    }

    private Long parseEmployeeId(String employeeId) {
        if (employeeId == null || employeeId.isBlank()) {
            return 0L;
        }
        String digits = employeeId.replaceAll("\\D", "");
        if (digits.isBlank()) {
            return 0L;
        }
        return Long.parseLong(digits);
    }

    private LocalDateTime parseTimestamp(String ts) {
        if (ts == null || ts.isBlank()) {
            return LocalDateTime.now();
        }
        try {
            return OffsetDateTime.parse(ts).toLocalDateTime();
        } catch (Exception ignored) {
            return LocalDateTime.parse(ts.replace("Z", ""));
        }
    }
}
