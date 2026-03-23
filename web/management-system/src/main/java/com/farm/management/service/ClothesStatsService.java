package com.farm.management.service;

import com.farm.management.dto.ClothesStatsRequest;
import com.farm.management.dto.ClothesStatsResponse;
import com.farm.management.entity.ClothesStats;
import com.farm.management.repository.ClothesStatsRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClothesStatsService {

    private final ClothesStatsRepository clothesStatsRepository;

    public ClothesStatsResponse create(ClothesStatsRequest request) {
        ClothesStats stats = ClothesStats.builder()
                .color(request.color())
                .count(request.count())
                .cameraId(request.cameraId())
                .timestamp(request.timestamp())
                .build();
        ClothesStats saved = clothesStatsRepository.save(stats);
        log.info("Stored clothes stats color={} count={} cameraId={}", saved.getColor(), saved.getCount(), saved.getCameraId());
        return toResponse(saved);
    }

    public List<ClothesStatsResponse> findAll(LocalDate date) {
        List<ClothesStats> rows;
        if (date != null) {
            LocalDateTime from = date.atStartOfDay();
            LocalDateTime to = date.plusDays(1).atStartOfDay().minusNanos(1);
            rows = clothesStatsRepository.findByTimestampBetween(from, to);
        } else {
            rows = clothesStatsRepository.findAll();
        }
        return rows.stream().map(this::toResponse).toList();
    }

    public Map<String, Long> aggregateColors() {
        return clothesStatsRepository.findAll().stream()
                .collect(Collectors.groupingBy(
                        ClothesStats::getColor,
                        Collectors.summingLong(row -> row.getCount() == null ? 0 : row.getCount())
                ));
    }

    private ClothesStatsResponse toResponse(ClothesStats stats) {
        return new ClothesStatsResponse(
                stats.getId(),
                stats.getColor(),
                stats.getCount(),
                stats.getCameraId(),
                stats.getTimestamp()
        );
    }
}
