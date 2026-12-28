package com.stratlab.engine.metrics;

import com.stratlab.engine.backtest.BacktestResult;
import java.util.OptionalDouble;

/**
 * Годишна волатилност: стандартното отклонение на дневните доходности · √N, като N е броят дни
 * с цени в годината (252 за акции и ETF, 365 за крипто).
 */
public final class Volatility implements Metric {

    public static final String NAME = "volatility";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public OptionalDouble calculate(BacktestResult result) {
        double[] returns = result.equityCurve().dailyReturns();
        return OptionalDouble.of(
                sampleDeviation(returns) * Math.sqrt(result.assetType().tradingDaysPerYear()));
    }

    static double mean(double[] values) {
        double sum = 0;
        for (double value : values) {
            sum += value;
        }
        return sum / values.length;
    }

    /** Отклонение на извадка (дели се на n − 1), като {@code stddev_samp} в PostgreSQL. При една стойност е 0. */
    private static double sampleDeviation(double[] values) {
        if (values.length < 2) {
            return 0;
        }
        double mean = mean(values);
        double squares = 0;
        for (double value : values) {
            squares += (value - mean) * (value - mean);
        }
        return Math.sqrt(squares / (values.length - 1));
    }
}
