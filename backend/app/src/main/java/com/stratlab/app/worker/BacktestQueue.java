package com.stratlab.app.worker;

import com.stratlab.app.entity.BacktestEntity;
import com.stratlab.app.entity.BacktestMetricsEntity;
import com.stratlab.app.entity.EquityPointEntity;
import com.stratlab.app.entity.EquityPointId;
import com.stratlab.app.entity.PriceBarEntity;
import com.stratlab.app.entity.TradeEntity;
import com.stratlab.app.repository.BacktestRepository;
import com.stratlab.app.repository.PriceBarRepository;
import com.stratlab.app.service.Commissions;
import com.stratlab.engine.backtest.BacktestRequest;
import com.stratlab.engine.backtest.BacktestResult;
import com.stratlab.engine.backtest.EquityPoint;
import com.stratlab.engine.marketdata.Bar;
import com.stratlab.engine.marketdata.PriceSeries;
import com.stratlab.engine.metrics.Cagr;
import com.stratlab.engine.metrics.MaxDrawdown;
import com.stratlab.engine.metrics.SharpeRatio;
import com.stratlab.engine.metrics.TotalReturn;
import com.stratlab.engine.metrics.Volatility;
import com.stratlab.engine.metrics.WinRate;
import com.stratlab.engine.portfolio.Trade;
import com.stratlab.engine.strategy.Strategy;
import com.stratlab.engine.strategy.StrategyFactory;
import com.stratlab.engine.strategy.StrategyParameters;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Опашката с backtest-и: таблицата {@code backtests} и резултатите към нея. */
@Component
class BacktestQueue implements JobQueue<BacktestRequest, BacktestOutcome> {

    private final BacktestRepository backtests;
    private final PriceBarRepository priceBars;
    private final StrategyFactory strategies;
    private final EntityManager entityManager;

    BacktestQueue(BacktestRepository backtests, PriceBarRepository priceBars, StrategyFactory strategies,
                  EntityManager entityManager) {
        this.backtests = backtests;
        this.priceBars = priceBars;
        this.strategies = strategies;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public Optional<Long> claim() {
        return backtests.claimNext();
    }

    @Override
    @Transactional(readOnly = true)
    public BacktestRequest load(Long id) {
        BacktestEntity backtest = backtests.findById(id).orElseThrow();
        List<Bar> bars = priceBars
                .findPeriod(backtest.getAsset().getId(), backtest.getStartDate(), backtest.getEndDate())
                .stream().map(BacktestQueue::toBar).toList();
        if (bars.size() < BacktestRequest.MIN_DAYS) {
            throw new JobFailedException("Няма достатъчно цени за " + backtest.getAsset().getSymbol()
                    + " в избрания период: има " + bars.size() + ", а са нужни поне " + BacktestRequest.MIN_DAYS);
        }
        Strategy strategy = strategies.create(backtest.getStrategyCode(),
                StrategyParameters.of(backtest.getParameters()));
        return new BacktestRequest(backtest.getAsset().getType(), new PriceSeries(bars), strategy,
                backtest.getInitialCapital().doubleValue(),
                Commissions.toModel(backtest.getCommissionKind(), backtest.getCommissionValue()));
    }

    @Override
    @Transactional
    public void complete(Long id, BacktestOutcome outcome) {
        // Първо статусът: заключва реда и проверява, че задачата още съществува и е наша.
        if (backtests.markDone(id) != 1) {
            throw new IllegalStateException("Backtest " + id + " вече не е RUNNING");
        }
        BacktestEntity backtest = backtests.getReferenceById(id);
        BacktestResult result = outcome.result();
        // persist, а не save: ключовете се знаят предварително и save би правил по един SELECT на ред.
        entityManager.persist(toEntity(backtest, outcome));
        for (Trade trade : result.trades()) {
            entityManager.persist(new TradeEntity(backtest, trade.date(), trade.side(),
                    Decimals.of(trade.price(), 20, 8), Decimals.of(trade.quantity(), 28, 10),
                    Decimals.of(trade.commission(), 18, 8)));
        }
        for (EquityPoint point : result.equityCurve().points()) {
            entityManager.persist(new EquityPointEntity(
                    new EquityPointId(id, point.date()), Decimals.money(point.equity())));
        }
    }

    @Override
    @Transactional
    public void fail(Long id, String message) {
        backtests.markFailed(id, message);
    }

    private static BacktestMetricsEntity toEntity(BacktestEntity backtest, BacktestOutcome outcome) {
        Map<String, Double> metrics = outcome.metrics();
        return new BacktestMetricsEntity(backtest,
                Decimals.money(outcome.result().equityCurve().last().equity()),
                Decimals.metric(metrics.get(TotalReturn.NAME)),
                Decimals.metric(metrics.get(Cagr.NAME)),
                Decimals.metric(metrics.get(MaxDrawdown.NAME)),
                Decimals.metric(metrics.get(Volatility.NAME)),
                Decimals.metric(metrics.get(SharpeRatio.NAME)),
                outcome.result().trades().size(),
                Decimals.metric(metrics.get(WinRate.NAME)));
    }

    private static Bar toBar(PriceBarEntity bar) {
        return new Bar(bar.getBarDate(), bar.getOpen().doubleValue(), bar.getHigh().doubleValue(),
                bar.getLow().doubleValue(), bar.getClose().doubleValue(), bar.getVolume().doubleValue());
    }
}
