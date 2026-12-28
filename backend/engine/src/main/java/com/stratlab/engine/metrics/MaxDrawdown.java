package com.stratlab.engine.metrics;

import com.stratlab.engine.backtest.BacktestResult;
import com.stratlab.engine.backtest.EquityPoint;
import java.util.OptionalDouble;

/** Максимален спад: най-голямото падане от досегашен връх, от 0 до 1. Стойност 0.3 е спад от 30%. */
public final class MaxDrawdown implements Metric {

    public static final String NAME = "max_drawdown";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public OptionalDouble calculate(BacktestResult result) {
        double peak = 0;
        double maxDrawdown = 0;
        for (EquityPoint point : result.equityCurve().points()) {
            peak = Math.max(peak, point.equity());
            maxDrawdown = Math.max(maxDrawdown, 1 - point.equity() / peak);
        }
        return OptionalDouble.of(maxDrawdown);
    }
}
