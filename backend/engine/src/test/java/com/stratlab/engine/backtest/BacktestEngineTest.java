package com.stratlab.engine.backtest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

import com.stratlab.engine.commission.CommissionModel;
import com.stratlab.engine.commission.FixedCommission;
import com.stratlab.engine.commission.PercentageCommission;
import com.stratlab.engine.marketdata.AssetType;
import com.stratlab.engine.marketdata.Bar;
import com.stratlab.engine.marketdata.PriceSeries;
import com.stratlab.engine.portfolio.Order;
import com.stratlab.engine.portfolio.Side;
import com.stratlab.engine.portfolio.Trade;
import com.stratlab.engine.strategy.ParameterSpec;
import com.stratlab.engine.strategy.Strategy;
import com.stratlab.engine.strategy.StrategyContext;
import com.stratlab.engine.strategy.StrategyFactory;
import com.stratlab.engine.strategy.StrategyParameters;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;

class BacktestEngineTest {

    private static final LocalDate DAY_1 = LocalDate.of(2024, 1, 1);
    private static final LocalDate DAY_2 = DAY_1.plusDays(1);
    private static final LocalDate DAY_3 = DAY_1.plusDays(2);
    private static final CommissionModel NO_COMMISSION = new FixedCommission(0);
    private static final Offset<Double> EPS = within(1e-9);

    private final BacktestEngine engine = new BacktestEngine();

    @Test
    void buyAndHoldFrom100To110GivesExactlyTheExpectedReturn() {
        // Примерът от плана: 10 000, комисионна 0,1%, цената расте от 100 до 110.
        PriceSeries series = series(bar(DAY_1, 100, 100), bar(DAY_2, 100, 110));

        BacktestResult result = run(series, buyAndHold(), 10_000, new PercentageCommission(0.1));

        double finalEquity = result.equityCurve().last().equity();
        assertThat(finalEquity).isCloseTo(10_000 / 1.001 * 1.1, EPS);
        assertThat(finalEquity / 10_000 - 1).isCloseTo(0.098901, within(1e-6));
    }

    @Test
    void ordersAreExecutedAtTheOpenOfTheNextDay() {
        // Стратегията решава при затваряне 100, но купува на 120, защото на другия ден отваря там.
        PriceSeries series = series(bar(DAY_1, 90, 100), bar(DAY_2, 120, 150), bar(DAY_3, 200, 180));

        BacktestResult result = run(series, buyAndHold(), 1_200, NO_COMMISSION);

        assertThat(result.trades()).containsExactly(new Trade(DAY_2, Side.BUY, 120, 10, 0));
        assertThat(result.equityCurve().points()).containsExactly(
                new EquityPoint(DAY_1, 1_200),    // още е само в пари
                new EquityPoint(DAY_2, 1_500),    // 10 броя по цената на затваряне
                new EquityPoint(DAY_3, 1_800));
    }

    @Test
    void orderFromTheLastDayIsNotExecuted() {
        PriceSeries series = series(bar(DAY_1, 100, 100), bar(DAY_2, 100, 100));
        Strategy buysOnTheLastDay = strategy((bar, context) -> {
            if (bar.date().equals(DAY_2)) {
                context.submit(Order.buyWithCash(100));
            }
        });

        BacktestResult result = run(series, buysOnTheLastDay, 1_000, NO_COMMISSION);

        assertThat(result.trades()).isEmpty();
        assertThat(result.equityCurve().last().equity()).isEqualTo(1_000);
    }

    @Test
    void rejectedOrdersAreSkippedAndTheRestGoOn() {
        PriceSeries series = series(bar(DAY_1, 100, 100), bar(DAY_2, 100, 100), bar(DAY_3, 100, 100));
        Strategy careless = strategy((bar, context) -> {
            if (bar.date().equals(DAY_1)) {
                context.submit(Order.sellAll());              // няма какво да се продаде
                context.submit(Order.buyWithCash(5_000));     // няма толкова пари
                context.submit(Order.buyWithCash(400));
            }
        });

        BacktestResult result = run(series, careless, 1_000, NO_COMMISSION);

        assertThat(result.trades()).containsExactly(new Trade(DAY_2, Side.BUY, 100, 4, 0));
        assertThat(result.equityCurve().points()).hasSize(3);
    }

    @Test
    void strategySeesTheDayAfterYesterdaysOrdersAreExecuted() {
        PriceSeries series = series(bar(DAY_1, 100, 100), bar(DAY_2, 100, 100), bar(DAY_3, 100, 100));
        List<Double> cashSeen = new ArrayList<>();
        Strategy strategy = strategy((bar, context) -> {
            assertThat(context.currentBar()).isEqualTo(bar);
            cashSeen.add(context.portfolio().cash());
            if (bar.date().equals(DAY_1)) {
                context.submit(Order.buyWithCash(300));
            }
        });

        run(series, strategy, 1_000, NO_COMMISSION);

        assertThat(cashSeen).containsExactly(1_000.0, 700.0, 700.0);
    }

    @Test
    void sameEngineCanRunManyBacktests() {
        PriceSeries series = series(bar(DAY_1, 100, 100), bar(DAY_2, 100, 110));

        BacktestResult first = run(series, buyAndHold(), 1_000, NO_COMMISSION);
        BacktestResult second = run(series, buyAndHold(), 1_000, NO_COMMISSION);

        assertThat(second.trades()).isEqualTo(first.trades());
        assertThat(second.equityCurve().points()).isEqualTo(first.equityCurve().points());
    }

    @Test
    void rejectsInvalidRequests() {
        PriceSeries oneDay = series(bar(DAY_1, 100, 100));
        PriceSeries twoDays = series(bar(DAY_1, 100, 100), bar(DAY_2, 100, 100));

        assertThatIllegalArgumentException().isThrownBy(() -> run(oneDay, buyAndHold(), 1_000, NO_COMMISSION));
        assertThatIllegalArgumentException().isThrownBy(() -> run(twoDays, buyAndHold(), 0, NO_COMMISSION));
        assertThatIllegalArgumentException().isThrownBy(() -> run(twoDays, buyAndHold(), Double.NaN, NO_COMMISSION));
    }

    private BacktestResult run(PriceSeries series, Strategy strategy, double capital, CommissionModel commission) {
        return engine.run(new BacktestRequest(AssetType.STOCK, series, strategy, capital, commission));
    }

    private static Strategy buyAndHold() {
        return new StrategyFactory().create("BUY_AND_HOLD", StrategyParameters.of(Map.of()));
    }

    /** Стратегия за тест, която прави точно каквото ѝ кажем. */
    private static Strategy strategy(BiConsumer<Bar, StrategyContext> action) {
        return new Strategy() {
            @Override
            public String getCode() {
                return "TEST";
            }

            @Override
            public List<ParameterSpec> getParameterSpecs() {
                return List.of();
            }

            @Override
            public StrategyParameters getParameters() {
                return StrategyParameters.empty();
            }

            @Override
            public void onBar(Bar bar, StrategyContext context) {
                action.accept(bar, context);
            }
        };
    }

    private static PriceSeries series(Bar... bars) {
        return new PriceSeries(List.of(bars));
    }

    private static Bar bar(LocalDate date, double open, double close) {
        return new Bar(date, open, Math.max(open, close), Math.min(open, close), close, 1_000);
    }
}
