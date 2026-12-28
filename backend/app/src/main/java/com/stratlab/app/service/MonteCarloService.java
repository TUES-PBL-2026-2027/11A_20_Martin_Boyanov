package com.stratlab.app.service;

import com.stratlab.app.entity.BacktestEntity;
import com.stratlab.app.entity.JobStatus;
import com.stratlab.app.entity.MonteCarloRunEntity;
import com.stratlab.app.repository.BacktestRepository;
import com.stratlab.app.repository.MonteCarloRunRepository;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Приема нови Monte Carlo симулации върху завършен backtest. Изпълнява ги worker-ът. */
@Service
@Transactional(readOnly = true)
public class MonteCarloService {

    private static final int MIN_SIMULATIONS = 100;
    private static final int MAX_SIMULATIONS = 100_000;
    private static final int MAX_HORIZON_DAYS = 3_650;

    private final BacktestRepository backtests;
    private final MonteCarloRunRepository runs;

    MonteCarloService(BacktestRepository backtests, MonteCarloRunRepository runs) {
        this.backtests = backtests;
        this.runs = runs;
    }

    /** @param seed за повторяем резултат; ако е {@code null}, се избира случаен и се записва */
    @Transactional
    public MonteCarloRunEntity submit(Long userId, Long backtestId, int simulations, int horizonDays, Long seed) {
        BacktestEntity backtest = backtests.findByIdAndUserId(backtestId, userId)
                .orElseThrow(() -> new NotFoundException("Няма такъв backtest"));
        if (backtest.getStatus() != JobStatus.DONE) {
            throw new InvalidRequestException("Прогноза се прави само върху успешно завършен backtest");
        }
        if (simulations < MIN_SIMULATIONS || simulations > MAX_SIMULATIONS) {
            throw new InvalidRequestException(
                    "Симулациите трябва да са от " + MIN_SIMULATIONS + " до " + MAX_SIMULATIONS);
        }
        if (horizonDays < 1 || horizonDays > MAX_HORIZON_DAYS) {
            throw new InvalidRequestException("Хоризонтът трябва да е от 1 до " + MAX_HORIZON_DAYS + " дни");
        }
        long usedSeed = seed == null ? ThreadLocalRandom.current().nextLong() : seed;
        return runs.save(new MonteCarloRunEntity(backtest, simulations, horizonDays, usedSeed));
    }

    public MonteCarloRunEntity get(Long userId, Long runId) {
        return runs.findByIdAndBacktestUserId(runId, userId)
                .orElseThrow(() -> new NotFoundException("Няма такава симулация"));
    }

    public List<MonteCarloRunEntity> list(Long userId, Long backtestId) {
        BacktestEntity backtest = backtests.findByIdAndUserId(backtestId, userId)
                .orElseThrow(() -> new NotFoundException("Няма такъв backtest"));
        return runs.findByBacktestIdOrderByCreatedAtDescIdDesc(backtest.getId());
    }
}
