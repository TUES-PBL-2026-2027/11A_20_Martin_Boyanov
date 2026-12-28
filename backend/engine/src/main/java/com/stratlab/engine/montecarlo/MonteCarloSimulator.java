package com.stratlab.engine.montecarlo;

import com.stratlab.engine.backtest.EquityCurve;
import java.util.Random;

/**
 * Monte Carlo прогноза чрез bootstrap: бъдещето се сглобява от случайно изтеглени (с връщане) дневни
 * доходности от миналото. Приема, че дните са независими и че миналото е представително.
 */
public final class MonteCarloSimulator {

    private final long seed;

    /** @param seed едно и също число дава един и същ резултат */
    public MonteCarloSimulator(long seed) {
        this.seed = seed;
    }

    /**
     * Симулира {@code runs} възможни бъдещи пътя по {@code horizonDays} дни. Всеки започва от
     * последния капитал на кривата.
     */
    public MonteCarloResult simulate(EquityCurve curve, int runs, int horizonDays) {
        if (runs < 1 || horizonDays < 1) {
            throw new IllegalArgumentException("Нужни са поне една симулация и един ден хоризонт");
        }
        double[] returns = curve.dailyReturns();
        if (returns.length == 0) {
            throw new IllegalArgumentException("Кривата трябва да има поне две точки");
        }
        // Нов генератор при всяко извикване. Алгоритъмът на java.util.Random е част от
        // документацията му, затова резултатът е същият и на друга машина или версия на Java.
        Random random = new Random(seed);
        double initialEquity = curve.last().equity();
        double[] finalValues = new double[runs];
        for (int run = 0; run < runs; run++) {
            double equity = initialEquity;
            for (int day = 0; day < horizonDays; day++) {
                equity *= 1 + returns[random.nextInt(returns.length)];
            }
            finalValues[run] = equity;
        }
        return new MonteCarloResult(initialEquity, finalValues);
    }
}
