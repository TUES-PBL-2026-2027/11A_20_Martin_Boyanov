package com.stratlab.engine.metrics;

import com.stratlab.engine.backtest.BacktestResult;
import com.stratlab.engine.backtest.EquityCurve;
import java.util.OptionalDouble;

/** Обща доходност: последен капитал / първи капитал − 1. Стойност 0.25 е +25%. */
public final class TotalReturn implements Metric {

    public static final String NAME = "total_return";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public OptionalDouble calculate(BacktestResult result) {
        EquityCurve curve = result.equityCurve();
        return OptionalDouble.of(curve.last().equity() / curve.first().equity() - 1);
    }
}
