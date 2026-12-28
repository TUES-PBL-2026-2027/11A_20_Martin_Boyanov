package com.stratlab.engine.montecarlo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Разпределението на крайния капитал от всички симулирани пътища. */
public final class MonteCarloResult {

    private final double initialEquity;
    private final double[] finalValues;   // подредени във възходящ ред

    MonteCarloResult(double initialEquity, double[] finalValues) {
        this.initialEquity = initialEquity;
        this.finalValues = finalValues.clone();
        Arrays.sort(this.finalValues);
        if (this.finalValues.length == 0) {
            throw new IllegalArgumentException("Няма симулации");
        }
        // NaN и безкрайност се подреждат накрая, затова стига да се провери последната стойност.
        if (!(max() < Double.POSITIVE_INFINITY)) {
            throw new ArithmeticException(
                    "Симулираният капитал е твърде голям: backtest-ът е твърде кратък за такъв хоризонт");
        }
    }

    /**
     * Стойността, под която са {@code p} процента от симулациите; {@code p} е от 0 до 100.
     * Между две съседни стойности се взима пропорционално, като {@code percentile_cont} в PostgreSQL.
     */
    public double percentile(double p) {
        if (!(p >= 0 && p <= 100)) {
            throw new IllegalArgumentException("Процентилът трябва да е от 0 до 100: " + p);
        }
        double index = p / 100 * (finalValues.length - 1);
        int below = (int) index;
        int above = Math.min(below + 1, finalValues.length - 1);
        return finalValues[below] + (finalValues[above] - finalValues[below]) * (index - below);
    }

    /** Каква част от симулациите завършват под началния капитал, от 0 до 1. */
    public double probabilityOfLoss() {
        int losses = 0;
        while (losses < finalValues.length && finalValues[losses] < initialEquity) {
            losses++;
        }
        return (double) losses / finalValues.length;
    }

    public Histogram histogram(int binCount) {
        if (binCount < 1) {
            throw new IllegalArgumentException("Нужен е поне един интервал: " + binCount);
        }
        double width = (max() - min()) / binCount;
        int[] counts = new int[binCount];
        for (double value : finalValues) {
            // Най-голямата стойност е точно на последната граница и влиза в последния интервал.
            int bin = width == 0 ? 0 : (int) ((value - min()) / width);
            counts[Math.min(bin, binCount - 1)]++;
        }
        List<Double> edges = new ArrayList<>();
        for (int i = 0; i < binCount; i++) {
            edges.add(min() + i * width);
        }
        edges.add(max());
        return new Histogram(edges, Arrays.stream(counts).boxed().toList());
    }

    private double min() {
        return finalValues[0];
    }

    private double max() {
        return finalValues[finalValues.length - 1];
    }
}
