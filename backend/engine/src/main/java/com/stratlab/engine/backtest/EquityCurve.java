package com.stratlab.engine.backtest;

import java.util.List;

/** Кривата на капитала: по една точка за всеки ден с цена. */
public final class EquityCurve {

    private final List<EquityPoint> points;

    public EquityCurve(List<EquityPoint> points) {
        this.points = List.copyOf(points);
        if (this.points.isEmpty()) {
            throw new IllegalArgumentException("Кривата на капитала е празна");
        }
    }

    public List<EquityPoint> points() {
        return points;
    }

    public EquityPoint first() {
        return points.get(0);
    }

    public EquityPoint last() {
        return points.get(points.size() - 1);
    }

    /** Доходността за всеки ден спрямо предишния: 0.01 = +1%. С една стойност по-малко от точките. */
    public double[] dailyReturns() {
        double[] returns = new double[points.size() - 1];
        for (int i = 0; i < returns.length; i++) {
            double previous = points.get(i).equity();
            double current = points.get(i + 1).equity();
            // Ако капиталът е свършил, той остава 0 и няма спрямо какво да се смята доходност.
            returns[i] = previous == 0 ? 0 : current / previous - 1;
        }
        return returns;
    }
}
