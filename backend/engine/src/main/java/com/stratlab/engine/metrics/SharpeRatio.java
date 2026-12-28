package com.stratlab.engine.metrics;

import com.stratlab.engine.backtest.BacktestResult;
import java.util.OptionalDouble;

/**
 * Sharpe ratio: доходност за единица риск. Формулата е средна дневна доходност / отклонение · √N,
 * с безрискова доходност 0. Без риск (волатилност 0) не е дефинирана.
 */
public final class SharpeRatio implements Metric {

    public static final String NAME = "sharpe";

    /** В базата волатилността е с 6 знака. По-малка от това се записва като 0 и идва само от закръгляне. */
    private static final double MIN_VOLATILITY = 0.5e-6;

    private final Metric volatility = new Volatility();

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public OptionalDouble calculate(BacktestResult result) {
        double yearlyRisk = volatility.calculate(result).orElseThrow();
        if (yearlyRisk < MIN_VOLATILITY) {
            return OptionalDouble.empty();
        }
        // mean / σ · √N е същото като (mean · N) / (σ · √N).
        double yearlyReturn = Volatility.mean(result.equityCurve().dailyReturns())
                * result.assetType().tradingDaysPerYear();
        return OptionalDouble.of(yearlyReturn / yearlyRisk);
    }
}
