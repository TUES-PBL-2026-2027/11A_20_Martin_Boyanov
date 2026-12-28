package com.stratlab.engine.indicator;

/** Проверките, които са еднакви за всички индикатори. */
final class IndicatorChecks {

    private IndicatorChecks() {
    }

    static int requireValidPeriod(int period) {
        if (period < 1) {
            throw new IllegalArgumentException("Периодът трябва да е поне 1: " + period);
        }
        return period;
    }

    static void requireValidPrice(double price) {
        if (!(price > 0 && price < Double.POSITIVE_INFINITY)) {
            throw new IllegalArgumentException("Цената трябва да е положителна: " + price);
        }
    }

    static void requireReady(Indicator indicator) {
        if (!indicator.isReady()) {
            throw new IllegalStateException("Индикаторът още няма достатъчно цени");
        }
    }
}
