package com.farm.management.service;

import com.farm.management.dto.AttendanceRequest;
import com.farm.management.dto.AttendanceResponse;
import com.farm.management.entity.Attendance;
import com.farm.management.entity.Employee;
import com.farm.management.exception.ResourceNotFoundException;
import com.farm.management.repository.AttendanceRepository;
import com.farm.management.repository.EmployeeRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;

    public AttendanceResponse create(AttendanceRequest request) {
        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.employeeId()));

        Attendance attendance = Attendance.builder()
                .employeeId(request.employeeId())
                .cameraId(request.cameraId())
                .timestamp(request.timestamp())
                .status(request.status())
                .build();

        Attendance saved = attendanceRepository.save(attendance);
        log.info("Attendance created for employeeId={} at {}", request.employeeId(), request.timestamp());
        return toResponse(saved, employee.getName());
    }

    public List<AttendanceResponse> findAll(LocalDate date, Long employeeId) {
        List<Attendance> rows;

        if (employeeId != null) {
            rows = attendanceRepository.findByEmployeeId(employeeId);
        } else if (date != null) {
            LocalDateTime from = date.atStartOfDay();
            LocalDateTime to = date.plusDays(1).atStartOfDay().minusNanos(1);
            rows = attendanceRepository.findByTimestampBetween(from, to);
        } else {
            rows = attendanceRepository.findAll();
        }

        return rows.stream().map(this::toResponseWithLookup).toList();
    }

    public long countPresentEmployees() {
        return attendanceRepository.findAll().stream()
                .filter(a -> a.getStatus() != null && a.getStatus().name().equals("IN"))
                .map(Attendance::getEmployeeId)
                .distinct()
                .count();
    }

    private AttendanceResponse toResponseWithLookup(Attendance attendance) {
        String employeeName = employeeRepository.findById(attendance.getEmployeeId())
                .map(Employee::getName)
                .orElse("Unknown");
        return toResponse(attendance, employeeName);
    }

    private AttendanceResponse toResponse(Attendance attendance, String employeeName) {
        return new AttendanceResponse(
                attendance.getId(),
                attendance.getEmployeeId(),
                employeeName,
                attendance.getCameraId(),
                attendance.getTimestamp(),
                attendance.getStatus()
        );
    }
}
