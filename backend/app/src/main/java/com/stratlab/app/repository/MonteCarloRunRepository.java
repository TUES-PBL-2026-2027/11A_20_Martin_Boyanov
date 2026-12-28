package com.stratlab.app.repository;

import com.stratlab.app.entity.MonteCarloRunEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface MonteCarloRunRepository extends JpaRepository<MonteCarloRunEntity, Long> {

    /** Като {@link BacktestRepository#claimNext()}; функцията е във {@code V3__claim_next_monte_carlo_run.sql}. */
    @Query(value = "SELECT claim_next_monte_carlo_run()", nativeQuery = true)
    Optional<Long> claimNext();

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE monte_carlo_runs SET status = 'DONE', finished_at = now()
            WHERE  id = :id AND status = 'RUNNING'""", nativeQuery = true)
    int markDone(Long id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE monte_carlo_runs SET status = 'FAILED', finished_at = now(), error_message = :message
            WHERE  id = :id AND status = 'RUNNING'""", nativeQuery = true)
    int markFailed(Long id, String message);

    Optional<MonteCarloRunEntity> findByIdAndBacktestUserId(Long id, Long userId);

    List<MonteCarloRunEntity> findByBacktestIdOrderByCreatedAtDescIdDesc(Long backtestId);
}
