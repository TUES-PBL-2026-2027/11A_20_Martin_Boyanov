package com.stratlab.engine.marketdata;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BarTest {

    private static final LocalDate DAY = LocalDate.of(2024, 1, 2);

    @Test
    void acceptsValidBar() {
        assertThatCode(() -> new Bar(DAY, 100, 105, 99, 104, 0)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource({
            "100, 101,  99, 105, 1000",       // high под close
            "100, 105, 101, 104, 1000",       // low над open
            "  1,   2,   0,   1, 1000",       // нулева цена
            "  1,   2,  -1,   1, 1000",       // отрицателна цена
            "100, 105,  99, 104,   -1",       // отрицателен обем
            "NaN, 105,  99, 104, 1000",
            "100, Infinity, 99, 104, 1000"
    })
    void rejectsInvalidBar(double open, double high, double low, double close, double volume) {
        assertThatIllegalArgumentException().isThrownBy(() -> new Bar(DAY, open, high, low, close, volume));
    }
}
