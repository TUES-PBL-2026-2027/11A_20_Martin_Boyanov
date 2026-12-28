package com.stratlab.engine.metrics;

import com.stratlab.engine.backtest.BacktestResult;
import com.stratlab.engine.backtest.EquityCurve;
import java.time.temporal.ChronoUnit;
import java.util.OptionalDouble;

/**
 * Средногодишна доходност: (последен / първи капитал)<sup>365 / календарни дни</sup> − 1.
 *
 * <p>Период под една година не се преизчислява на годишна база и стойността е равна на общата
 * доходност. Иначе +10% за два дни би станало „+3 500 000 000% годишно“: безсмислено число, което не се
 * събира и в колоната {@code cagr}. При точно 365 дни двете правила дават едно и също.
 */
public final class Cagr implements Metric {

    public static final String NAME = "cagr";

    private static final double DAYS_PER_YEAR = 365;

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public OptionalDouble calculate(BacktestResult result) {
        EquityCurve curve = result.equityCurve();
        double growth = curve.last().equity() / curve.first().equity();
        long days = ChronoUnit.DAYS.between(curve.first().date(), curve.last().date());
        return OptionalDouble.of(Math.pow(growth, DAYS_PER_YEAR / Math.max(days, DAYS_PER_YEAR)) - 1);
    }
}
