package com.stratlab.engine.portfolio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

import com.stratlab.engine.commission.CommissionModel;
import com.stratlab.engine.commission.FixedCommission;
import com.stratlab.engine.commission.PercentageCommission;
import java.time.LocalDate;
import java.util.Random;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PortfolioTest {

    private static final LocalDate DAY = LocalDate.of(2024, 1, 2);
    private static final CommissionModel NO_COMMISSION = new FixedCommission(0);
    private static final Offset<Double> EPS = within(1e-9);

    @Test
    void startsWithOnlyCash() {
        Portfolio portfolio = new Portfolio(10_000, NO_COMMISSION);

        assertThat(portfolio.cash()).isEqualTo(10_000);
        assertThat(portfolio.position().isOpen()).isFalse();
        assertThat(portfolio.equity(123)).isEqualTo(10_000);
    }

    @Test
    void buyPaysCommissionFromTheOrderAmount() {
        Portfolio portfolio = new Portfolio(1_000, new FixedCommission(10));

        Trade trade = portfolio.execute(Order.buyWithCash(510), 100, DAY);

        assertThat(trade).isEqualTo(new Trade(DAY, Side.BUY, 100, 5, 10));
        assertThat(portfolio.cash()).isCloseTo(490, EPS);
        assertThat(portfolio.position().quantity()).isCloseTo(5, EPS);
        assertThat(portfolio.equity(100)).isCloseTo(990, EPS);
    }

    @Test
    void buyAndHoldFrom100To110WithPercentageCommission() {
        // Примерът от плана: 10 000 при цена 100 и 0,1% комисионна, после цената става 110.
        Portfolio portfolio = new Portfolio(10_000, new PercentageCommission(0.1));

        portfolio.execute(Order.buyWithCash(10_000), 100, DAY);

        assertThat(portfolio.cash()).isCloseTo(0, EPS);
        assertThat(portfolio.equity(110)).isCloseTo(10_000 / 1.001 * 1.1, EPS);
    }

    @Test
    void averagePriceIsWeightedByQuantity() {
        Portfolio portfolio = new Portfolio(1_000, NO_COMMISSION);

        portfolio.execute(Order.buyWithCash(100), 100, DAY);              // 1 брой по 100
        portfolio.execute(Order.buyWithCash(150), 50, DAY.plusDays(1));   // 3 броя по 50

        assertThat(portfolio.position().quantity()).isCloseTo(4, EPS);
        assertThat(portfolio.position().averagePrice()).isCloseTo(62.5, EPS);
    }

    @Test
    void sellAllClosesThePositionAndReturnsCashMinusCommission() {
        Portfolio portfolio = new Portfolio(1_000, new FixedCommission(10));
        portfolio.execute(Order.buyWithCash(510), 100, DAY);

        Trade trade = portfolio.execute(Order.sellAll(), 120, DAY.plusDays(1));

        assertThat(trade).isEqualTo(new Trade(DAY.plusDays(1), Side.SELL, 120, 5, 10));
        assertThat(portfolio.cash()).isCloseTo(490 + 5 * 120 - 10, EPS);
        assertThat(portfolio.position().isOpen()).isFalse();
        assertThat(portfolio.position().averagePrice()).isZero();
    }

    @Test
    void rejectsBuyingWithMoreCashThanAvailable() {
        Portfolio portfolio = new Portfolio(100, NO_COMMISSION);

        assertRejectedWithoutChange(portfolio, Order.buyWithCash(100.01), 10);
    }

    @Test
    void rejectsBuyingWhenAmountOnlyCoversTheCommission() {
        Portfolio portfolio = new Portfolio(100, new FixedCommission(10));

        assertRejectedWithoutChange(portfolio, Order.buyWithCash(10), 10);
    }

    @Test
    void rejectsSellingWithoutPosition() {
        Portfolio portfolio = new Portfolio(100, NO_COMMISSION);

        assertRejectedWithoutChange(portfolio, Order.sellAll(), 10);
    }

    @Test
    void rejectsSellingWhenCommissionCannotBePaid() {
        Portfolio portfolio = new Portfolio(110, new FixedCommission(10));
        portfolio.execute(Order.buyWithCash(110), 100, DAY);   // 1 брой, 0 пари

        // Продажбата носи 5, а комисионната е 10.
        assertRejectedWithoutChange(portfolio, Order.sellAll(), 5);
    }

    @Test
    void cashNeverBecomesNegativeWhenSpendingEverything() {
        Random random = new Random(42);
        for (int i = 0; i < 10_000; i++) {
            double cash = 1 + random.nextDouble() * 1_000_000;
            double price = 0.0001 + random.nextDouble() * 100_000;
            Portfolio portfolio = new Portfolio(cash, new PercentageCommission(random.nextDouble()));

            portfolio.execute(Order.buyWithCash(cash), price, DAY);

            assertThat(portfolio.cash()).isBetween(0.0, 1e-6);
        }
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -1, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsInvalidNumbers(double value) {
        Portfolio portfolio = new Portfolio(100, NO_COMMISSION);

        assertThatIllegalArgumentException().isThrownBy(() -> new Portfolio(value, NO_COMMISSION));
        assertThatIllegalArgumentException().isThrownBy(() -> Order.buyWithCash(value));
        assertThatIllegalArgumentException().isThrownBy(() -> portfolio.execute(Order.buyWithCash(10), value, DAY));
        assertThatIllegalArgumentException().isThrownBy(() -> portfolio.equity(value));
    }

    private static void assertRejectedWithoutChange(Portfolio portfolio, Order order, double price) {
        double cashBefore = portfolio.cash();
        double quantityBefore = portfolio.position().quantity();

        assertThatExceptionOfType(OrderRejectedException.class)
                .isThrownBy(() -> portfolio.execute(order, price, DAY));

        assertThat(portfolio.cash()).isEqualTo(cashBefore);
        assertThat(portfolio.position().quantity()).isEqualTo(quantityBefore);
    }
}
