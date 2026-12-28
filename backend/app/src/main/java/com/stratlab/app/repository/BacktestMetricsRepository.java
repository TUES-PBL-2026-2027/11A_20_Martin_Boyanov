package com.stratlab.app.repository;

import com.stratlab.app.entity.BacktestMetricsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BacktestMetricsRepository extends JpaRepository<BacktestMetricsEntity, Long> {
}
