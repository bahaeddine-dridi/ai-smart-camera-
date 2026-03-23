package com.farm.management.controller;

import com.farm.management.dto.AIClothesResult;
import com.farm.management.dto.AIFaceResult;
import com.farm.management.dto.AIProcessRequest;
import com.farm.management.dto.AttendanceRequest;
import com.farm.management.dto.ClothesStatsRequest;
import com.farm.management.dto.FaceRegisterRequest;
import com.farm.management.dto.FaceRegisterResponse;
import com.farm.management.dto.LiveAnalysisResponse;
import com.farm.management.entity.enums.AttendanceStatus;
import com.farm.management.repository.EmployeeRepository;
import com.farm.management.service.AIService;
import com.farm.management.service.AttendanceService;
import com.farm.management.service.ClothesStatsService;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AIController {

    private final AIService aiService;
    private final EmployeeRepository employeeRepository;
    private final AttendanceService attendanceService;
    private final ClothesStatsService clothesStatsService;

    private final Map<String, LocalDateTime> lastAttendanceByEmployee = new ConcurrentHashMap<>();
    private final Map<String, LocalDateTime> lastColorByCamera = new ConcurrentHashMap<>();

    @PostMapping("/live-analyze")
    public LiveAnalysisResponse liveAnalyze(@Valid @RequestBody AIProcessRequest request) {
        AIFaceResult faceResult = aiService.callFaceRecognition(request);
        AIClothesResult clothesResult = aiService.callClothesDetection(request);

        LocalDateTime ts = parseTimestamp(faceResult.timestamp());
        persistAttendanceIfNeeded(faceResult, request.cameraId(), ts);
        persistClothesIfNeeded(clothesResult, request.cameraId(), ts);

        return new LiveAnalysisResponse(
                request.cameraId(),
                faceResult.timestamp(),
                faceResult.employeeId(),
                faceResult.confidence(),
                clothesResult.color(),
                clothesResult.count(),
                "Live analysis completed"
        );
    }

    @PostMapping("/register-face")
    public FaceRegisterResponse registerFace(@Valid @RequestBody FaceRegisterRequest request) {
        return aiService.callFaceRegister(request);
    }

    private void persistAttendanceIfNeeded(AIFaceResult faceResult, String cameraId, LocalDateTime ts) {
        String externalId = faceResult.employeeId();
        if (externalId == null || externalId.isBlank() || "unknown".equalsIgnoreCase(externalId)) {
            return;
        }

        employeeRepository.findByExternalId(externalId).ifPresent(employee -> {
            String key = employee.getId() + "|" + cameraId + "|IN";
            LocalDateTime previous = lastAttendanceByEmployee.get(key);
            if (previous != null && previous.plusSeconds(30).isAfter(ts)) {
                return;
            }

            attendanceService.create(new AttendanceRequest(
                    employee.getId(),
                    cameraId,
                    ts,
                    AttendanceStatus.IN
            ));
            lastAttendanceByEmployee.put(key, ts);
        });
    }

    private void persistClothesIfNeeded(AIClothesResult clothesResult, String cameraId, LocalDateTime ts) {
        if (clothesResult.color() == null || clothesResult.color().isBlank() || "NONE".equalsIgnoreCase(clothesResult.color())) {
            return;
        }
        if (clothesResult.count() == null || clothesResult.count() <= 0) {
            return;
        }

        String key = cameraId + "|" + clothesResult.color();
        LocalDateTime previous = lastColorByCamera.get(key);
        if (previous != null && previous.plusSeconds(5).isAfter(ts)) {
            return;
        }

        clothesStatsService.create(new ClothesStatsRequest(
                clothesResult.color(),
                clothesResult.count(),
                cameraId,
                ts
        ));
        lastColorByCamera.put(key, ts);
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
