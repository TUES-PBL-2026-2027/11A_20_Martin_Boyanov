package com.stratlab.engine.metrics;

import com.stratlab.engine.backtest.BacktestResult;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Смята всички метрики. Работи само с интерфейса {@link Metric} и не знае кои точно са те. */
public final class MetricsCalculator {

    private final List<Metric> metrics;

    public MetricsCalculator(List<Metric> metrics) {
        this.metrics = List.copyOf(metrics);
    }

    /** Метриките от плана. */
    public static MetricsCalculator standard() {
        return new MetricsCalculator(List.of(new TotalReturn(), new Cagr(), new MaxDrawdown(),
                new Volatility(), new SharpeRatio(), new WinRate()));
    }

    /** Стойностите по име. Метрика, която не е дефинирана за този резултат, липсва. */
    public Map<String, Double> calculateAll(BacktestResult result) {
        Map<String, Double> values = new LinkedHashMap<>();
        for (Metric metric : metrics) {
            metric.calculate(result).ifPresent(value -> values.put(metric.name(), value));
        }
        return values;
    }
}
