package com.farm.management.service;

import com.farm.management.dto.DashboardStatsResponse;
import com.farm.management.repository.EmployeeRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final EmployeeRepository employeeRepository;
    private final AttendanceService attendanceService;
    private final CameraService cameraService;
    private final ClothesStatsService clothesStatsService;

    public DashboardStatsResponse getStats() {
        Map<String, Long> colors = new LinkedHashMap<>();
        colors.put("RED", 0L);
        colors.put("BLUE", 0L);
        colors.put("GREEN", 0L);

        colors.putAll(clothesStatsService.aggregateColors());

        return new DashboardStatsResponse(
                employeeRepository.count(),
                attendanceService.countPresentEmployees(),
            Math.max(cameraService.countAll(), 1),
                colors
        );
    }
}
