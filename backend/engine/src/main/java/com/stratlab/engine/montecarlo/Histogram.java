package com.stratlab.engine.montecarlo;

import java.util.List;

/**
 * Хистограма с равни интервали.
 *
 * @param bins   границите на интервалите: с една повече от броя им
 * @param counts колко стойности има във всеки интервал
 */
public record Histogram(List<Double> bins, List<Integer> counts) {

    public Histogram {
        bins = List.copyOf(bins);
        counts = List.copyOf(counts);
        if (bins.size() != counts.size() + 1) {
            throw new IllegalArgumentException("Границите трябва да са с една повече от интервалите");
        }
    }
}
