package com.stratlab.app.repository;

import com.stratlab.app.entity.BacktestEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BacktestRepository extends JpaRepository<BacktestEntity, Long> {

    /** Историята на потребителя, най-новите са първи. */
    List<BacktestEntity> findByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    Optional<BacktestEntity> findByIdAndUserId(Long id, Long userId);
}
