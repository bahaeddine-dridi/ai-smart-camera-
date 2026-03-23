package com.farm.management.repository;

import com.farm.management.entity.Attendance;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findByEmployeeId(Long employeeId);

    List<Attendance> findByTimestampBetween(LocalDateTime from, LocalDateTime to);
}
