package com.stratlab.app.repository;

import com.stratlab.app.entity.ComparisonEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComparisonRepository extends JpaRepository<ComparisonEntity, Long> {

    List<ComparisonEntity> findByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    /** Заедно с елементите и backtest-ите им, с една заявка. */
    @EntityGraph(attributePaths = "items.backtest")
    Optional<ComparisonEntity> findByIdAndUserId(Long id, Long userId);
}
