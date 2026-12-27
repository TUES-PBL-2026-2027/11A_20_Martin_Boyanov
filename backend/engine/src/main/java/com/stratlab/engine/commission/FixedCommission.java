package com.stratlab.engine.commission;

/** Една и съща сума за всяка сделка, независимо от размера ѝ. */
public final class FixedCommission implements CommissionModel {

    private final double fee;

    public FixedCommission(double fee) {
        if (!(fee >= 0 && fee < Double.POSITIVE_INFINITY)) {
            throw new IllegalArgumentException("Комисионната не може да е отрицателна: " + fee);
        }
        this.fee = fee;
    }

    @Override
    public double calculate(double price, double quantity) {
        return fee;
    }

    @Override
    public double affordableQuantity(double price, double cashAmount) {
        return Math.max(0, cashAmount - fee) / price;
    }
}
