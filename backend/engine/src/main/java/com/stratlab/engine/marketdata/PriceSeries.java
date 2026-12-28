package com.stratlab.engine.marketdata;

import java.util.List;

/** Дневните цени на един актив, подредени по дата и без повторения. Не се променят след създаване. */
public final class PriceSeries {

    private final List<Bar> bars;

    /** @throws IllegalArgumentException ако няма цени или датите не са в строго нарастващ ред */
    public PriceSeries(List<Bar> bars) {
        this.bars = List.copyOf(bars);
        if (this.bars.isEmpty()) {
            throw new IllegalArgumentException("Няма цени");
        }
        for (int i = 1; i < this.bars.size(); i++) {
            Bar previous = this.bars.get(i - 1);
            Bar current = this.bars.get(i);
            if (!current.date().isAfter(previous.date())) {
                throw new IllegalArgumentException(
                        "Датите трябва да растат, а след " + previous.date() + " идва " + current.date());
            }
        }
    }

    public List<Bar> bars() {
        return bars;
    }

    public int size() {
        return bars.size();
    }
}
