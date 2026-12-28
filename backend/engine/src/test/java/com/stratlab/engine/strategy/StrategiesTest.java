package com.stratlab.engine.strategy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.stratlab.engine.portfolio.Side;
import com.stratlab.engine.portfolio.Trade;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Поведението на четирите стратегии върху кратки цени, проверени на ръка. */
class StrategiesTest {

    private static final LocalDate JAN_1 = LocalDate.of(2024, 1, 1);

    @Test
    void buyAndHoldBuysOnceWithEverything() {
        StrategyRunner runner = run("BUY_AND_HOLD", Map.of(), 1_000, 100, 50, 200, 10);

        assertThat(runner.trades()).containsExactly(new Trade(JAN_1.plusDays(1), Side.BUY, 50, 20, 0));
        assertThat(runner.portfolio().cash()).isZero();
    }

    @Test
    void dcaBuysEveryNDaysUntilTheCashRunsOut() {
        // 250 = 100 + 100 + 50: последната покупка е с остатъка.
        StrategyRunner runner = run("DCA", Map.of("amount", 100, "intervalDays", 2), 250,
                10, 10, 10, 10, 10, 10, 10, 10, 10);

        assertThat(runner.trades()).extracting(Trade::date)
                .containsExactly(JAN_1.plusDays(1), JAN_1.plusDays(3), JAN_1.plusDays(5));
        assertThat(runner.trades()).extracting(Trade::quantity).containsExactly(10.0, 10.0, 5.0);
        assertThat(runner.portfolio().cash()).isZero();
    }

    @Test
    void dcaKeepsItsScheduleWhenADateFallsOnAWeekend() {
        StrategyRunner runner = new StrategyRunner(create("DCA", Map.of("amount", 100, "intervalDays", 5)), 1_000);

        // Понеделник 1.01 → вноски на 1, 6 (събота), 11, 16. Борсата работи само в делнични дни.
        for (int day = 1; day <= 17; day++) {
            LocalDate date = LocalDate.of(2024, 1, day);
            if (date.getDayOfWeek().getValue() < 6) {
                runner.day(date, 10);
            }
        }

        // Нареждането от 6-и се подава в понеделник, 8-и. Следващото пак е на 11-и, а не на 13-и.
        assertThat(runner.trades()).extracting(trade -> trade.date().getDayOfMonth())
                .containsExactly(2, 9, 12, 17);
    }

    @Test
    void smaBuysOnCrossUpAndSellsOnCrossDown() {
        // SMA 2 / SMA 5: цената пада, после расте, после пак пада.
        StrategyRunner runner = run("SMA_CROSSOVER", Map.of("fast", 2, "slow", 5), 1_000,
                50, 40, 30, 20, 10,     // ден 5: бързата (15) е под бавната (30), само се запомня
                10,                     // 10 срещу 22
                40,                     // 25 срещу 22: пресичане нагоре → покупка на следващия ден
                40,                     // изпълнена покупка на 40
                40,
                10,                     // 25 срещу 28: пресичане надолу → продажба на следващия ден
                20);

        assertThat(runner.trades()).containsExactly(
                new Trade(JAN_1.plusDays(7), Side.BUY, 40, 25, 0),
                new Trade(JAN_1.plusDays(10), Side.SELL, 20, 25, 0));
    }

    @Test
    void smaDoesNotBuyWhenTheFastAverageIsAboveFromTheStart() {
        StrategyRunner runner = run("SMA_CROSSOVER", Map.of("fast", 2, "slow", 5), 1_000,
                10, 20, 30, 40, 50, 60, 70, 80);

        assertThat(runner.trades()).isEmpty();
        assertThat(runner.pending()).isEmpty();
    }

    @Test
    void smaTouchIsNotACross() {
        // На ден 6 двете средни са точно 10. Важно е от коя страна са били преди това.
        StrategyRunner fromAbove = run("SMA_CROSSOVER", Map.of("fast", 2, "slow", 5), 1_000,
                10, 10, 10, 10, 12, 8, 20);     // отгоре → равни → отгоре
        StrategyRunner fromBelow = run("SMA_CROSSOVER", Map.of("fast", 2, "slow", 5), 1_000,
                20, 10, 10, 10, 12, 8, 20);     // отдолу → равни → отгоре

        assertThat(fromAbove.pending()).isEmpty();
        assertThat(fromBelow.pending()).hasSize(1);
        assertThat(fromBelow.trades()).isEmpty();
    }

    @Test
    void rsiBuysWhenOversoldAndSellsWhenOverbought() {
        StrategyRunner runner = run("RSI_MEAN_REVERSION", Map.of("period", 2, "oversold", 30, "overbought", 70), 1_000,
                100, 90, 80,            // само спадове: RSI 0 → покупка
                50,                     // изпълнена на 50; RSI пак е 0, но вече има позиция
                100,                    // RSI 77 → продажба
                120,                    // изпълнена на 120; RSI е над 70, но няма какво да се продаде
                130);

        assertThat(runner.trades()).containsExactly(
                new Trade(JAN_1.plusDays(3), Side.BUY, 50, 20, 0),
                new Trade(JAN_1.plusDays(5), Side.SELL, 120, 20, 0));
        assertThat(runner.portfolio().cash()).isCloseTo(2_400, within(1e-9));
    }

    @Test
    void indicatorStrategiesWaitUntilTheirIndicatorsAreReady() {
        StrategyRunner sma = run("SMA_CROSSOVER", Map.of("fast", 2, "slow", 5), 1_000, 50, 10, 50, 10);
        StrategyRunner rsi = run("RSI_MEAN_REVERSION", Map.of("period", 5), 1_000, 50, 40, 30, 20, 10);

        assertThat(sma.pending()).isEmpty();
        assertThat(rsi.pending()).isEmpty();
    }

    @Test
    void doesNotTryToBuyWithoutMoney() {
        for (StrategyDescriptor descriptor : new StrategyFactory().available()) {
            StrategyRunner runner = run(descriptor.code(), Map.of(), 0.001, 10, 10, 10);
            assertThat(runner.pending()).as(descriptor.code()).isEmpty();
            assertThat(runner.trades()).as(descriptor.code()).isEmpty();
        }
    }

    private static StrategyRunner run(String code, Map<String, Integer> params, double cash, double... prices) {
        return new StrategyRunner(create(code, params), cash).days(prices);
    }

    private static Strategy create(String code, Map<String, Integer> params) {
        return new StrategyFactory().create(code, StrategyParameters.of(params));
    }
}
