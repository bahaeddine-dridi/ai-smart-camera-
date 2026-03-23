package com.farm.management.repository;

import com.farm.management.entity.ClothesStats;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClothesStatsRepository extends JpaRepository<ClothesStats, Long> {
    List<ClothesStats> findByTimestampBetween(LocalDateTime from, LocalDateTime to);
}
