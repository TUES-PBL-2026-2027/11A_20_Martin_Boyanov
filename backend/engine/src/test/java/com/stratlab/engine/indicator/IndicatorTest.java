package com.stratlab.engine.indicator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.within;

import java.util.stream.Stream;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class IndicatorTest {

    private static final Offset<Double> EPS = within(1e-9);

    @Test
    void smaIsTheAverageOfTheLastPrices() {
        Indicator sma = new SimpleMovingAverage(3);

        feed(sma, 10, 20, 30);
        assertThat(sma.value()).isCloseTo(20, EPS);

        feed(sma, 100);   // 10 излиза от прозореца
        assertThat(sma.value()).isCloseTo(50, EPS);
    }

    @Test
    void emaStartsFromTheSimpleAverageAndThenWeighsNewPricesMore() {
        Indicator ema = new ExponentialMovingAverage(3);   // тежест 2 / (3 + 1) = 0,5

        feed(ema, 10, 20, 30);
        assertThat(ema.value()).isCloseTo(20, EPS);

        feed(ema, 40);
        assertThat(ema.value()).isCloseTo(30, EPS);        // 20 + (40 − 20) · 0,5
    }

    @Test
    void rsiUsesWilderSmoothing() {
        Indicator rsi = new RelativeStrengthIndex(2);

        feed(rsi, 10, 12, 11);   // промени +2 и −1: средна печалба 1, средна загуба 0,5
        assertThat(rsi.value()).isCloseTo(100 - 100 / (1 + 1 / 0.5), EPS);

        feed(rsi, 13);           // печалба (1 · 1 + 2) / 2 = 1,5; загуба (0,5 · 1 + 0) / 2 = 0,25
        assertThat(rsi.value()).isCloseTo(100 - 100 / (1 + 1.5 / 0.25), EPS);
    }

    @Test
    void rsiAtTheExtremes() {
        Indicator onlyUp = new RelativeStrengthIndex(3);
        Indicator onlyDown = new RelativeStrengthIndex(3);
        Indicator flat = new RelativeStrengthIndex(3);

        feed(onlyUp, 10, 11, 12, 13);
        feed(onlyDown, 13, 12, 11, 10);
        feed(flat, 10, 10, 10, 10);

        assertThat(onlyUp.value()).isEqualTo(100);
        assertThat(onlyDown.value()).isZero();
        assertThat(flat.value()).isEqualTo(50);
    }

    static Stream<Arguments> indicatorsAndNeededPrices() {
        return Stream.of(
                Arguments.of(new SimpleMovingAverage(5), 5),
                Arguments.of(new ExponentialMovingAverage(5), 5),
                Arguments.of(new RelativeStrengthIndex(5), 6));   // 5 промени са между 6 цени
    }

    @ParameterizedTest
    @MethodSource("indicatorsAndNeededPrices")
    void hasNoValueUntilThereAreEnoughPrices(Indicator indicator, int neededPrices) {
        for (int i = 1; i <= neededPrices; i++) {
            assertThat(indicator.isReady()).isFalse();
            assertThatIllegalStateException().isThrownBy(indicator::value);
            indicator.update(100 + i);
        }
        assertThat(indicator.isReady()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -1, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsInvalidPrices(double price) {
        assertThatIllegalArgumentException().isThrownBy(() -> new SimpleMovingAverage(2).update(price));
        assertThatIllegalArgumentException().isThrownBy(() -> new ExponentialMovingAverage(2).update(price));
        assertThatIllegalArgumentException().isThrownBy(() -> new RelativeStrengthIndex(2).update(price));
    }

    @Test
    void rejectsInvalidPeriod() {
        assertThatIllegalArgumentException().isThrownBy(() -> new SimpleMovingAverage(0));
        assertThatIllegalArgumentException().isThrownBy(() -> new ExponentialMovingAverage(-1));
        assertThatIllegalArgumentException().isThrownBy(() -> new RelativeStrengthIndex(0));
    }

    private static void feed(Indicator indicator, double... prices) {
        for (double price : prices) {
            indicator.update(price);
        }
    }
}
