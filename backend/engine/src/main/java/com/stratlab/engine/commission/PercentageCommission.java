package com.stratlab.engine.commission;

/** Комисионна като процент от стойността на сделката. */
public final class PercentageCommission implements CommissionModel {

    private final double rate;

    /** @param percent в проценти, както е в базата: 0.1 означава 0,1% */
    public PercentageCommission(double percent) {
        if (!(percent >= 0 && percent < 100)) {
            throw new IllegalArgumentException("Процентът трябва да е от 0 до 100 (без 100): " + percent);
        }
        this.rate = percent / 100;
    }

    @Override
    public double calculate(double price, double quantity) {
        return price * quantity * rate;
    }

    @Override
    public double affordableQuantity(double price, double cashAmount) {
        // cashAmount = price * quantity + price * quantity * rate
        return cashAmount / (price * (1 + rate));
    }
}
