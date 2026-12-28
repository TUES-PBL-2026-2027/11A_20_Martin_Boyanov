package com.stratlab.engine.marketdata;

import java.time.LocalDate;
import java.util.Objects;

/** Дневна свещ (OHLCV): цените на актива и изтъргуваният обем за един ден. */
public record Bar(LocalDate date, double open, double high, double low, double close, double volume) {

    /** Същите правила като ограниченията на таблицата {@code price_bars}. */
    public Bar {
        Objects.requireNonNull(date, "date");
        if (!(low > 0 && high < Double.POSITIVE_INFINITY)) {
            throw new IllegalArgumentException("Цените трябва да са положителни: " + date);
        }
        if (!(low <= Math.min(open, close) && high >= Math.max(open, close))) {
            throw new IllegalArgumentException("Отварянето и затварянето трябва да са между low и high: " + date);
        }
        if (!(volume >= 0 && volume < Double.POSITIVE_INFINITY)) {
            throw new IllegalArgumentException("Обемът не може да е отрицателен: " + date);
        }
    }
}
