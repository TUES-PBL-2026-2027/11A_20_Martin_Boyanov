package com.stratlab.app.repository;

import com.stratlab.app.entity.MonteCarloRunEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MonteCarloRunRepository extends JpaRepository<MonteCarloRunEntity, Long> {

    List<MonteCarloRunEntity> findByBacktestIdOrderByCreatedAtDescIdDesc(Long backtestId);
}
