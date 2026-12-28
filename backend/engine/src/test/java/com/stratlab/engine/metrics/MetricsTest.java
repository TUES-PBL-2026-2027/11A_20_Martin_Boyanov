package com.stratlab.engine.metrics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.stratlab.engine.backtest.BacktestResult;
import com.stratlab.engine.backtest.EquityCurve;
import com.stratlab.engine.backtest.EquityPoint;
import com.stratlab.engine.marketdata.AssetType;
import com.stratlab.engine.portfolio.Side;
import com.stratlab.engine.portfolio.Trade;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;

/** Всички очаквани стойности са сметнати на ръка по формулите от плана. */
class MetricsTest {

    private static final LocalDate START = LocalDate.of(2023, 1, 1);
    private static final Offset<Double> EPS = within(1e-9);

    @Test
    void totalReturnComparesTheLastAndTheFirstEquity() {
        assertThat(calculate(new TotalReturn(), daily(100, 80, 125))).isCloseTo(0.25, EPS);
        assertThat(calculate(new TotalReturn(), daily(100, 0))).isEqualTo(-1);
    }

    @Test
    void cagrSpreadsTheReturnOverTheYears() {
        // Две години, общо +21% → 10% на година.
        assertThat(calculate(new Cagr(), curve(START, 100, START.plusDays(730), 121))).isCloseTo(0.1, EPS);
        assertThat(calculate(new Cagr(), curve(START, 100, START.plusDays(730), 0))).isEqualTo(-1);
    }

    @Test
    void cagrDoesNotAnnualizePeriodsShorterThanAYear() {
        assertThat(calculate(new Cagr(), curve(START, 100, START.plusDays(2), 110))).isCloseTo(0.1, EPS);
        assertThat(calculate(new Cagr(), curve(START, 100, START.plusDays(364), 110))).isCloseTo(0.1, EPS);
        assertThat(calculate(new Cagr(), curve(START, 100, START.plusDays(365), 110))).isCloseTo(0.1, EPS);
        assertThat(calculate(new Cagr(), curve(START, 100, START.plusDays(366), 110))).isLessThan(0.1);
    }

    @Test
    void maxDrawdownIsTheBiggestFallFromAPeak() {
        // Спад 20% (100 → 80), после нов връх 200 и спад 25% (200 → 150).
        assertThat(calculate(new MaxDrawdown(), daily(100, 80, 200, 160, 150, 190))).isCloseTo(0.25, EPS);
        assertThat(calculate(new MaxDrawdown(), daily(100, 110, 120))).isZero();
        assertThat(calculate(new MaxDrawdown(), daily(100, 0, 0))).isEqualTo(1);
    }

    @Test
    void volatilityUsesTheTradingDaysOfTheAssetType() {
        // Доходности +10% и −10%: средна 0, отклонение √((0,01 + 0,01) / 1).
        double dailyDeviation = Math.sqrt(0.02);

        assertThat(calculate(new Volatility(), result(AssetType.STOCK, daily(100, 110, 99))))
                .isCloseTo(dailyDeviation * Math.sqrt(252), EPS);
        assertThat(calculate(new Volatility(), result(AssetType.ETF, daily(100, 110, 99))))
                .isCloseTo(dailyDeviation * Math.sqrt(252), EPS);
        assertThat(calculate(new Volatility(), result(AssetType.CRYPTO, daily(100, 110, 99))))
                .isCloseTo(dailyDeviation * Math.sqrt(365), EPS);
    }

    @Test
    void sharpeIsReturnPerUnitOfRisk() {
        // Доходности +10% и +20%: средна 0,15, отклонение √(2 · 0,05²).
        assertThat(calculate(new SharpeRatio(), daily(100, 110, 132)))
                .isCloseTo(0.15 / Math.sqrt(0.005) * Math.sqrt(252), EPS);
    }

    @Test
    void sharpeIsUndefinedWithoutRisk() {
        assertUndefined(new SharpeRatio(), daily(100, 100, 100));   // само в пари
        assertUndefined(new SharpeRatio(), daily(100, 110));        // една доходност: няма отклонение
        // Точно +1% всеки ден: отклонението е само грешка от закръгляне, а не истински риск.
        assertUndefined(new SharpeRatio(), daily(100, 101, 102.01, 103.0301, 104.060401));
    }

    @Test
    void winRateMatchesEachSaleWithTheBuysBeforeIt() {
        List<Trade> trades = List.of(
                trade(Side.BUY, 100, 1, 0),
                trade(Side.BUY, 50, 1, 0),
                trade(Side.SELL, 80, 2, 0),       // 160 срещу 150: печалба
                trade(Side.BUY, 100, 1, 0),
                trade(Side.SELL, 90, 1, 0),       // загуба
                trade(Side.BUY, 10, 1, 0));       // още е отворена и не се брои

        assertThat(calculate(new WinRate(), withTrades(trades))).isEqualTo(0.5);
    }

    @Test
    void winRateIncludesTheCommissions() {
        // Цената расте от 100 до 101, но комисионните са общо 2.
        List<Trade> trades = List.of(trade(Side.BUY, 100, 1, 1), trade(Side.SELL, 101, 1, 1));

        assertThat(calculate(new WinRate(), withTrades(trades))).isZero();
    }

    @Test
    void winRateIsUndefinedWithoutClosedTrades() {
        assertThat(new WinRate().calculate(withTrades(List.of()))).isEmpty();
        assertThat(new WinRate().calculate(withTrades(List.of(trade(Side.BUY, 100, 1, 0))))).isEmpty();
    }

    @Test
    void calculatorReturnsAllDefinedMetricsByName() {
        Map<String, Double> values = MetricsCalculator.standard().calculateAll(result(AssetType.STOCK, daily(100, 110, 99)));

        // Няма сделки, затова win_rate липсва.
        assertThat(values).containsOnlyKeys("total_return", "cagr", "max_drawdown", "volatility", "sharpe");
        assertThat(values.get("total_return")).isCloseTo(-0.01, EPS);
        assertThat(values.get("max_drawdown")).isCloseTo(0.1, EPS);
    }

    private static double calculate(Metric metric, EquityCurve curve) {
        return calculate(metric, result(AssetType.STOCK, curve));
    }

    private static double calculate(Metric metric, BacktestResult result) {
        return metric.calculate(result).orElseThrow();
    }

    private static void assertUndefined(Metric metric, EquityCurve curve) {
        assertThat(metric.calculate(result(AssetType.STOCK, curve))).isEmpty();
    }

    private static BacktestResult result(AssetType type, EquityCurve curve) {
        return new BacktestResult(type, curve, List.of());
    }

    private static BacktestResult withTrades(List<Trade> trades) {
        return new BacktestResult(AssetType.STOCK, daily(100, 100), trades);
    }

    private static Trade trade(Side side, double price, double quantity, double commission) {
        return new Trade(START, side, price, quantity, commission);
    }

    private static EquityCurve curve(LocalDate from, double first, LocalDate to, double last) {
        return new EquityCurve(List.of(new EquityPoint(from, first), new EquityPoint(to, last)));
    }

    private static EquityCurve daily(double... values) {
        List<EquityPoint> points = new ArrayList<>();
        for (double value : values) {
            points.add(new EquityPoint(START.plusDays(points.size()), value));
        }
        return new EquityCurve(points);
    }
}
