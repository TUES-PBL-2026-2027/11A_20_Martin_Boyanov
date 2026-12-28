package com.stratlab.engine.backtest;

import com.stratlab.engine.commission.CommissionModel;
import com.stratlab.engine.marketdata.AssetType;
import com.stratlab.engine.marketdata.PriceSeries;
import com.stratlab.engine.strategy.Strategy;
import java.util.Objects;

/**
 * Всичко нужно за един backtest.
 *
 * @param strategy нова стратегия, която още не е виждала цени (стратегиите пазят състояние)
 */
public record BacktestRequest(
        AssetType assetType,
        PriceSeries series,
        Strategy strategy,
        double initialCapital,
        CommissionModel commission) {

    /** Решение в единия ден и изпълнение на следващия. */
    public static final int MIN_DAYS = 2;

    public BacktestRequest {
        Objects.requireNonNull(assetType, "assetType");
        Objects.requireNonNull(series, "series");
        Objects.requireNonNull(strategy, "strategy");
        Objects.requireNonNull(commission, "commission");
        if (!(initialCapital > 0 && initialCapital < Double.POSITIVE_INFINITY)) {
            throw new IllegalArgumentException("Началният капитал трябва да е положителен: " + initialCapital);
        }
        if (series.size() < MIN_DAYS) {
            throw new IllegalArgumentException("Нужни са цени за поне " + MIN_DAYS + " дни");
        }
    }
}
