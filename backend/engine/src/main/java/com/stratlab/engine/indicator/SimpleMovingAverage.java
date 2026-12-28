package com.stratlab.engine.indicator;

/** Пълзяща средна (SMA): средното аритметично на последните {@code period} цени. */
public final class SimpleMovingAverage implements Indicator {

    /** Кръгов буфер: най-старата цена се презаписва от най-новата. */
    private final double[] window;
    private int count;
    private int next;

    public SimpleMovingAverage(int period) {
        this.window = new double[IndicatorChecks.requireValidPeriod(period)];
    }

    @Override
    public void update(double price) {
        IndicatorChecks.requireValidPrice(price);
        window[next] = price;
        next = (next + 1) % window.length;
        count = Math.min(count + 1, window.length);
    }

    @Override
    public boolean isReady() {
        return count == window.length;
    }

    @Override
    public double value() {
        IndicatorChecks.requireReady(this);
        // Сборът се смята наново, а не се поддържа с „+ нова − стара“: така не се трупа грешка от закръгляне.
        double sum = 0;
        for (double price : window) {
            sum += price;
        }
        return sum / window.length;
    }
}
