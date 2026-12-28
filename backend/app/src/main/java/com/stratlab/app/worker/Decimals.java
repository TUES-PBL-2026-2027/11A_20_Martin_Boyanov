package com.stratlab.app.worker;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Превръща числата на engine (double) в десетични числа за колоните {@code numeric(precision, scale)}. */
final class Decimals {

    private Decimals() {
    }

    /** @throws JobFailedException ако числото не се събира в колоната */
    static BigDecimal of(double value, int precision, int scale) {
        BigDecimal rounded = BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP);
        if (rounded.precision() - rounded.scale() > precision - scale) {
            throw new JobFailedException("Резултатът е твърде голямо число и не може да се запише");
        }
        return rounded;
    }

    /** Пари: {@code numeric(20,2)}. */
    static BigDecimal money(double value) {
        return of(value, 20, 2);
    }

    /** Метрика: {@code numeric(12,6)}. Недефинираната ({@code null}) си остава такава. */
    static BigDecimal metric(Double value) {
        return value == null ? null : of(value, 12, 6);
    }
}
