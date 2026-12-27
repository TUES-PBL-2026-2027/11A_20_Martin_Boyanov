package com.stratlab.engine.portfolio;

/**
 * Нареждане от стратегия. Подава се в ден t, а се изпълнява на цената на отваряне в ден t+1.
 * Затова покупката се задава като сума в пари: количеството се знае чак при изпълнението.
 */
public final class Order {

    private final Side side;
    private final double cashAmount;

    private Order(Side side, double cashAmount) {
        this.side = side;
        this.cashAmount = cashAmount;
    }

    /** Покупка за дадена сума. Комисионната се плаща от същата сума. */
    public static Order buyWithCash(double amount) {
        if (!(amount > 0 && amount < Double.POSITIVE_INFINITY)) {
            throw new IllegalArgumentException("Сумата за покупка трябва да е положителна: " + amount);
        }
        return new Order(Side.BUY, amount);
    }

    /** Продажба на цялата позиция. */
    public static Order sellAll() {
        return new Order(Side.SELL, 0);
    }

    public Side side() {
        return side;
    }

    /** Сумата за покупка; 0 при продажба. */
    public double cashAmount() {
        return cashAmount;
    }

    @Override
    public String toString() {
        return side == Side.BUY ? "BUY за " + cashAmount : "SELL на цялата позиция";
    }
}
