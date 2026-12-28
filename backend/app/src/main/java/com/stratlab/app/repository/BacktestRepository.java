package com.stratlab.app.repository;

import com.stratlab.app.entity.BacktestEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface BacktestRepository extends JpaRepository<BacktestEntity, Long> {

    /**
     * Взима най-старата чакаща задача и я прави RUNNING. Празно, ако няма такава. Функцията е в
     * {@code V1__init.sql} и ползва {@code FOR UPDATE SKIP LOCKED}: двама worker-и не взимат една и съща.
     */
    @Query(value = "SELECT claim_next_backtest()", nativeQuery = true)
    Optional<Long> claimNext();

    /** Връща 0, ако задачата междувременно е изтрита или вече не е RUNNING. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE backtests SET status = 'DONE', finished_at = now()
            WHERE  id = :id AND status = 'RUNNING'""", nativeQuery = true)
    int markDone(Long id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE backtests SET status = 'FAILED', finished_at = now(), error_message = :message
            WHERE  id = :id AND status = 'RUNNING'""", nativeQuery = true)
    int markFailed(Long id, String message);

    /** Историята на потребителя, най-новите са първи. */
    @EntityGraph(attributePaths = "asset")
    List<BacktestEntity> findByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    @EntityGraph(attributePaths = "asset")
    Optional<BacktestEntity> findByIdAndUserId(Long id, Long userId);
}
