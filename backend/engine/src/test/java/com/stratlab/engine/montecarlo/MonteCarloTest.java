package com.stratlab.engine.montecarlo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

import com.stratlab.engine.backtest.EquityCurve;
import com.stratlab.engine.backtest.EquityPoint;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;

class MonteCarloTest {

    private static final Offset<Double> EPS = within(1e-9);

    @Test
    void sameSeedGivesTheSameResult() {
        EquityCurve curve = curve(100, 110, 99, 105, 103);
        MonteCarloSimulator simulator = new MonteCarloSimulator(42);

        Histogram first = simulator.simulate(curve, 500, 50).histogram(20);

        assertThat(simulator.simulate(curve, 500, 50).histogram(20)).isEqualTo(first);
        assertThat(new MonteCarloSimulator(42).simulate(curve, 500, 50).histogram(20)).isEqualTo(first);
        assertThat(new MonteCarloSimulator(43).simulate(curve, 500, 50).histogram(20)).isNotEqualTo(first);
    }

    @Test
    void startsFromTheLastEquityOfTheCurve() {
        // Единствената възможна доходност е +10%, затова всички пътища са еднакви: 110 · 1,1 · 1,1.
        MonteCarloResult result = new MonteCarloSimulator(1).simulate(curve(100, 110), 200, 2);

        assertThat(result.percentile(5)).isCloseTo(133.1, EPS);
        assertThat(result.percentile(95)).isCloseTo(133.1, EPS);
        assertThat(result.probabilityOfLoss()).isZero();
    }

    @Test
    void oneDayAheadPicksOnlyReturnsFromTheHistory() {
        // Доходности +100% и −50% с еднакъв шанс, последен капитал 100 → краят е 200 или 50.
        MonteCarloResult result = new MonteCarloSimulator(7).simulate(curve(100, 200, 100), 10_000, 1);

        assertThat(result.percentile(0)).isCloseTo(50, EPS);
        assertThat(result.percentile(100)).isCloseTo(200, EPS);
        assertThat(result.probabilityOfLoss()).isCloseTo(0.5, within(0.02));
    }

    @Test
    void averageOutcomeMatchesTheTheory() {
        // Средната доходност е 1% на ден, затова средният край след 10 дни е 1,01^10 от началото.
        EquityCurve curve = curve(100, 105, 101.85);   // +5% и −3%
        Histogram histogram = new MonteCarloSimulator(3).simulate(curve, 50_000, 10).histogram(2_000);

        double mean = 0;
        for (int i = 0; i < histogram.counts().size(); i++) {
            double middle = (histogram.bins().get(i) + histogram.bins().get(i + 1)) / 2;
            mean += middle * histogram.counts().get(i) / 50_000;
        }

        assertThat(mean).isCloseTo(101.85 * Math.pow(1.01, 10), within(0.5));
    }

    @Test
    void percentilesInterpolateBetweenNeighbours() {
        MonteCarloResult result = new MonteCarloResult(25, new double[] {40, 10, 30, 20});

        assertThat(result.percentile(0)).isEqualTo(10);
        assertThat(result.percentile(50)).isCloseTo(25, EPS);
        assertThat(result.percentile(90)).isCloseTo(37, EPS);
        assertThat(result.percentile(100)).isEqualTo(40);
        assertThatIllegalArgumentException().isThrownBy(() -> result.percentile(101));
        assertThatIllegalArgumentException().isThrownBy(() -> result.percentile(Double.NaN));
    }

    @Test
    void probabilityOfLossCountsOnlyValuesBelowTheStart() {
        assertThat(new MonteCarloResult(20, new double[] {40, 10, 30, 20}).probabilityOfLoss()).isEqualTo(0.25);
    }

    @Test
    void histogramCountsEveryValueOnce() {
        Histogram histogram = new MonteCarloResult(0, new double[] {0, 1, 4.9, 5, 9, 10}).histogram(2);

        assertThat(histogram.bins()).containsExactly(0.0, 5.0, 10.0);
        assertThat(histogram.counts()).containsExactly(3, 3);
    }

    @Test
    void histogramOfEqualValues() {
        Histogram histogram = new MonteCarloResult(5, new double[] {5, 5, 5}).histogram(3);

        assertThat(histogram.counts()).containsExactly(3, 0, 0);
    }

    @Test
    void rejectsInvalidArguments() {
        MonteCarloSimulator simulator = new MonteCarloSimulator(1);

        assertThatIllegalArgumentException().isThrownBy(() -> simulator.simulate(curve(100, 110), 0, 10));
        assertThatIllegalArgumentException().isThrownBy(() -> simulator.simulate(curve(100, 110), 10, 0));
        assertThatIllegalArgumentException().isThrownBy(() -> simulator.simulate(curve(100), 10, 10));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> simulator.simulate(curve(100, 110), 10, 10).histogram(0));
    }

    @Test
    void rejectsResultsThatGrowWithoutLimit() {
        // +50% всеки ден в продължение на 10 години не е число, което може да се запише.
        assertThatExceptionOfType(ArithmeticException.class)
                .isThrownBy(() -> new MonteCarloSimulator(1).simulate(curve(100, 150), 100, 3_650))
                .withMessageContaining("твърде кратък");
    }

    private static EquityCurve curve(double... values) {
        List<EquityPoint> points = new ArrayList<>();
        for (double value : values) {
            points.add(new EquityPoint(LocalDate.of(2024, 1, 1).plusDays(points.size()), value));
        }
        return new EquityCurve(points);
    }
}
