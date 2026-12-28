package com.stratlab.app.repository;

import com.stratlab.app.entity.StrategyConfigEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StrategyConfigRepository extends JpaRepository<StrategyConfigEntity, Long> {

    List<StrategyConfigEntity> findByUserIdOrderByName(Long userId);

    /** Търси само сред настройките на този потребител, за да не може да се отвори чужда. */
    Optional<StrategyConfigEntity> findByIdAndUserId(Long id, Long userId);

    Optional<StrategyConfigEntity> findByUserIdAndName(Long userId, String name);
}
