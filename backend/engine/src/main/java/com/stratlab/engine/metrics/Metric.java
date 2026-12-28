package com.stratlab.engine.metrics;

import com.stratlab.engine.backtest.BacktestResult;
import java.util.OptionalDouble;

/** Едно число, което описва резултата от backtest. Нова метрика се добавя с нов клас. */
public interface Metric {

    /** Името, както е колоната в таблицата {@code backtest_metrics}. */
    String name();

    /** Празно, ако метриката не е дефинирана за този резултат (NULL в базата). */
    OptionalDouble calculate(BacktestResult result);
}
