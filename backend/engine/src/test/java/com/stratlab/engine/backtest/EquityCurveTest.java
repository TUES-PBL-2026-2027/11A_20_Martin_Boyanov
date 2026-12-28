package com.stratlab.engine.backtest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class EquityCurveTest {

    private static final LocalDate DAY = LocalDate.of(2024, 1, 1);

    @Test
    void dailyReturnsCompareEachDayWithThePreviousOne() {
        EquityCurve curve = curve(100, 110, 99);

        assertThat(curve.dailyReturns()).containsExactly(new double[] {0.1, -0.1}, within(1e-12));
        assertThat(curve.first().equity()).isEqualTo(100);
        assertThat(curve.last().equity()).isEqualTo(99);
    }

    @Test
    void returnsAreZeroAfterTheCapitalIsGone() {
        assertThat(curve(100, 0, 0).dailyReturns()).containsExactly(-1, 0);
    }

    @Test
    void rejectsEmptyCurveAndInvalidEquity() {
        assertThatIllegalArgumentException().isThrownBy(() -> new EquityCurve(List.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> new EquityPoint(DAY, -0.01));
        assertThatIllegalArgumentException().isThrownBy(() -> new EquityPoint(DAY, Double.NaN));
    }

    private static EquityCurve curve(double first, double second, double third) {
        return new EquityCurve(List.of(new EquityPoint(DAY, first), new EquityPoint(DAY.plusDays(1), second),
                new EquityPoint(DAY.plusDays(2), third)));
    }
}
