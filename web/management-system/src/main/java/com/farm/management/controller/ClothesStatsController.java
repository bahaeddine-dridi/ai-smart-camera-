package com.farm.management.controller;

import com.farm.management.dto.AIClothesResult;
import com.farm.management.dto.AIProcessRequest;
import com.farm.management.dto.ClothesStatsRequest;
import com.farm.management.dto.ClothesStatsResponse;
import com.farm.management.service.AIService;
import com.farm.management.service.ClothesStatsService;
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
public class ClothesStatsController {

    private final ClothesStatsService clothesStatsService;
    private final AIService aiService;

    @PostMapping("/clothes-stats")
    @ResponseStatus(HttpStatus.CREATED)
    public ClothesStatsResponse receiveClothesStats(@Valid @RequestBody ClothesStatsRequest request) {
        return clothesStatsService.create(request);
    }

    @PostMapping("/clothes-stats/from-ai")
    @ResponseStatus(HttpStatus.CREATED)
    public ClothesStatsResponse receiveClothesStatsFromAI(@Valid @RequestBody AIProcessRequest request) {
        AIClothesResult aiResult = aiService.callClothesDetection(request);
        ClothesStatsRequest statsRequest = new ClothesStatsRequest(
                aiResult.color(),
                aiResult.count(),
                request.cameraId(),
                parseTimestamp(aiResult.timestamp())
        );
        return clothesStatsService.create(statsRequest);
    }

    @GetMapping("/clothes-stats")
    public List<ClothesStatsResponse> listClothesStats(@RequestParam(required = false) LocalDate date) {
        return clothesStatsService.findAll(date);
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
