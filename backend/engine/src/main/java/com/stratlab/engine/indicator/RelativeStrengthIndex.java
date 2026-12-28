package com.stratlab.engine.indicator;

/**
 * RSI (индекс на относителната сила) от 0 до 100: каква част от движението на цената е нагоре.
 * Средната печалба и средната загуба се изглаждат по метода на Wilder. Нужни са {@code period + 1}
 * цени, защото се работи с промените между съседни дни.
 */
public final class RelativeStrengthIndex implements Indicator {

    private final int period;
    private boolean hasPrevious;
    private double previousPrice;
    private int changes;
    private double averageGain;
    private double averageLoss;

    public RelativeStrengthIndex(int period) {
        this.period = IndicatorChecks.requireValidPeriod(period);
    }

    @Override
    public void update(double price) {
        IndicatorChecks.requireValidPrice(price);
        if (hasPrevious) {
            addChange(price - previousPrice);
        }
        previousPrice = price;
        hasPrevious = true;
    }

    private void addChange(double change) {
        // Първите period промени дават обикновена средна, след това всяка нова тежи 1/period (Wilder).
        changes = Math.min(changes + 1, period);
        averageGain += (Math.max(change, 0) - averageGain) / changes;
        averageLoss += (Math.max(-change, 0) - averageLoss) / changes;
    }

    @Override
    public boolean isReady() {
        return changes == period;
    }

    @Override
    public double value() {
        IndicatorChecks.requireReady(this);
        double total = averageGain + averageLoss;
        if (total == 0) {
            return 50;   // цената изобщо не се е променяла: нито препродаден, нито прекупен
        }
        // Същото като 100 − 100 / (1 + печалба / загуба), но без деление на 0, когато няма загуби.
        return 100 * averageGain / total;
    }
}
