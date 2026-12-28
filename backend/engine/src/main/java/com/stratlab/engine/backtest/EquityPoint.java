package com.stratlab.engine.backtest;

import java.time.LocalDate;
import java.util.Objects;

/** Капиталът (пари + позиция) в края на един ден. */
public record EquityPoint(LocalDate date, double equity) {

    public EquityPoint {
        Objects.requireNonNull(date, "date");
        if (!(equity >= 0 && equity < Double.POSITIVE_INFINITY)) {
            throw new IllegalArgumentException("Капиталът не може да е отрицателен: " + equity);
        }
    }
}
