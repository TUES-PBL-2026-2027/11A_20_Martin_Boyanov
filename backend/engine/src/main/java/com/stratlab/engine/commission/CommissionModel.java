package com.stratlab.engine.commission;

/** Как се изчислява комисионната на една сделка. */
public interface CommissionModel {

    /** Комисионната в пари за сделка с дадена цена и количество. */
    double calculate(double price, double quantity);

    /**
     * Най-голямото количество, което може да се купи с дадената сума, когато и комисионната
     * се плаща от нея. Връща 0, ако сумата не стига дори за комисионната.
     */
    double affordableQuantity(double price, double cashAmount);
}
