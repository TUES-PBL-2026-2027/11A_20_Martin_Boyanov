package com.stratlab.app.worker;

import com.stratlab.app.entity.MonteCarloRunEntity;
import com.stratlab.app.repository.EquityPointRepository;
import com.stratlab.app.repository.MonteCarloRunRepository;
import com.stratlab.engine.backtest.EquityCurve;
import com.stratlab.engine.backtest.EquityPoint;
import com.stratlab.engine.montecarlo.MonteCarloResult;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Опашката с Monte Carlo симулации: таблицата {@code monte_carlo_runs}. */
@Component
class MonteCarloQueue implements JobQueue<MonteCarloInput, MonteCarloResult> {

    private static final int HISTOGRAM_BINS = 30;

    private final MonteCarloRunRepository runs;
    private final EquityPointRepository equityPoints;

    MonteCarloQueue(MonteCarloRunRepository runs, EquityPointRepository equityPoints) {
        this.runs = runs;
        this.equityPoints = equityPoints;
    }

    @Override
    @Transactional
    public Optional<Long> claim() {
        return runs.claimNext();
    }

    @Override
    @Transactional(readOnly = true)
    public MonteCarloInput load(Long id) {
        MonteCarloRunEntity run = runs.findById(id).orElseThrow();
        EquityCurve curve = new EquityCurve(equityPoints.findCurve(run.getBacktest().getId()).stream()
                .map(point -> new EquityPoint(point.getPointDate(), point.getEquity().doubleValue()))
                .toList());
        return new MonteCarloInput(curve, run.getSimulations(), run.getHorizonDays(), run.getRandomSeed());
    }

    @Override
    @Transactional
    public void complete(Long id, MonteCarloResult result) {
        MonteCarloRunEntity run = runs.findById(id)
                .orElseThrow(() -> new IllegalStateException("Симулация " + id + " вече я няма"));
        run.setResult(Decimals.money(result.percentile(5)), Decimals.money(result.percentile(50)),
                Decimals.money(result.percentile(95)), Decimals.of(result.probabilityOfLoss(), 8, 6),
                result.histogram(HISTOGRAM_BINS));
        // Резултатът се записва преди статуса: ck_mc_result не допуска DONE без резултат.
        if (runs.markDone(id) != 1) {
            throw new IllegalStateException("Симулация " + id + " вече не е RUNNING");
        }
    }

    @Override
    @Transactional
    public void fail(Long id, String message) {
        runs.markFailed(id, message);
    }
}
