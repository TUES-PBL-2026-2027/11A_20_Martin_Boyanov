package com.stratlab.engine.backtest;

import static org.assertj.core.api.Assertions.assertThat;

import com.stratlab.engine.commission.PercentageCommission;
import com.stratlab.engine.marketdata.AssetType;
import com.stratlab.engine.marketdata.Bar;
import com.stratlab.engine.marketdata.PriceSeries;
import com.stratlab.engine.portfolio.Trade;
import com.stratlab.engine.strategy.StrategyFactory;
import com.stratlab.engine.strategy.StrategyParameters;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Никоя стратегия не може да ползва бъдеща цена. Пускаме я върху цени, които са еднакви до
 * отварянето на даден ден и съвсем различни след него. Сделките до този ден включително и
 * капиталът преди него трябва да са напълно същите.
 */
class LookAheadTest {

    private static final int DAYS = 400;
    private static final LocalDate START = LocalDate.of(2023, 1, 1);

    static Stream<Arguments> strategies() {
        return Stream.of(
                Arguments.of("BUY_AND_HOLD", Map.of()),
                Arguments.of("DCA", Map.of("amount", 100, "intervalDays", 7)),
                Arguments.of("SMA_CROSSOVER", Map.of("fast", 5, "slow", 20)),
                Arguments.of("RSI_MEAN_REVERSION", Map.of("period", 5, "oversold", 35, "overbought", 65)));
    }

    @ParameterizedTest
    @MethodSource("strategies")
    void futurePricesDoNotChangeThePast(String code, Map<String, Integer> params) {
        List<Bar> original = randomBars(1);
        List<Bar> other = randomBars(2);
        BacktestResult expected = run(code, params, original);
        assertThat(expected.trades()).as("тестът има смисъл само ако има сделки").isNotEmpty();

        for (int day = 1; day < DAYS; day++) {
            BacktestResult actual = run(code, params, changedAfterTheOpenOf(day, original, other));

            // Сделката в самия ден е решена предния ден и е на отварянето, затова и тя не се променя.
            assertThat(tradesUntil(day, actual)).isEqualTo(tradesUntil(day, expected));
            assertThat(actual.equityCurve().points().subList(0, day))
                    .isEqualTo(expected.equityCurve().points().subList(0, day));
        }
    }

    @Test
    void theChangedPricesReallyMatterAfterwards() {
        List<Bar> original = randomBars(1);
        List<Bar> changed = changedAfterTheOpenOf(100, original, randomBars(2));

        assertThat(run("BUY_AND_HOLD", Map.of(), changed).equityCurve().last())
                .isNotEqualTo(run("BUY_AND_HOLD", Map.of(), original).equityCurve().last());
    }

    private static BacktestResult run(String code, Map<String, Integer> params, List<Bar> bars) {
        return new BacktestEngine().run(new BacktestRequest(AssetType.CRYPTO, new PriceSeries(bars),
                new StrategyFactory().create(code, StrategyParameters.of(params)), 10_000, new PercentageCommission(0.1)));
    }

    /** Дните преди {@code day} и отварянето му са от {@code original}, а всичко останало е от {@code other}. */
    private static List<Bar> changedAfterTheOpenOf(int day, List<Bar> original, List<Bar> other) {
        List<Bar> bars = new ArrayList<>(original.subList(0, day));
        double open = original.get(day).open();
        double close = other.get(day).close();
        bars.add(new Bar(START.plusDays(day), open, Math.max(open, close), Math.min(open, close), close, 1_000));
        bars.addAll(other.subList(day + 1, DAYS));
        return bars;
    }

    private static List<Trade> tradesUntil(int day, BacktestResult result) {
        LocalDate last = START.plusDays(day);
        return result.trades().stream().filter(trade -> !trade.date().isAfter(last)).toList();
    }

    /** Случайни, но винаги едни и същи цени за даден seed. */
    private static List<Bar> randomBars(long seed) {
        Random random = new Random(seed);
        List<Bar> bars = new ArrayList<>();
        double close = 100;
        for (int i = 0; i < DAYS; i++) {
            double open = close * Math.exp(random.nextGaussian() * 0.005);
            close = open * Math.exp(random.nextGaussian() * 0.03);
            bars.add(new Bar(START.plusDays(i), open, Math.max(open, close) * 1.01, Math.min(open, close) * 0.99,
                    close, 1_000));
        }
        return bars;
    }
}
