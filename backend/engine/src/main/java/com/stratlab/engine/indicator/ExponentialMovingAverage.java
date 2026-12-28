package com.stratlab.engine.indicator;

/**
 * Експоненциална пълзяща средна (EMA): новите цени тежат повече от старите.
 * Започва от обикновената средна на първите {@code period} цени.
 */
public final class ExponentialMovingAverage implements Indicator {

    private final int period;
    private final double weight;
    private int count;
    private double average;

    public ExponentialMovingAverage(int period) {
        this.period = IndicatorChecks.requireValidPeriod(period);
        this.weight = 2.0 / (period + 1);
    }

    @Override
    public void update(double price) {
        IndicatorChecks.requireValidPrice(price);
        if (count < period) {
            count++;
            average += (price - average) / count;   // обикновена средна на цените досега
        } else {
            average += (price - average) * weight;
        }
    }

    @Override
    public boolean isReady() {
        return count == period;
    }

    @Override
    public double value() {
        IndicatorChecks.requireReady(this);
        return average;
    }
}
