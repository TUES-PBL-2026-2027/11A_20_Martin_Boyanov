package com.stratlab.engine.portfolio;

/** Притежаваното количество от актива. Отвън може само да се чете, променя я единствено {@link Portfolio}. */
public final class Position {

    private double quantity;
    private double averagePrice;

    Position() {
    }

    public double quantity() {
        return quantity;
    }

    /** Средната цена на покупка без комисионните; 0, ако няма позиция. */
    public double averagePrice() {
        return averagePrice;
    }

    public boolean isOpen() {
        return quantity > 0;
    }

    void increase(double addedQuantity, double price) {
        double newQuantity = quantity + addedQuantity;
        averagePrice = (quantity * averagePrice + addedQuantity * price) / newQuantity;
        quantity = newQuantity;
    }

    void close() {
        quantity = 0;
        averagePrice = 0;
    }
}
