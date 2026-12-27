package com.stratlab.engine.commission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class CommissionModelTest {

    @Test
    void percentageIsTakenFromTradeValue() {
        // 0,1% от 100 * 20 = 2000
        assertThat(new PercentageCommission(0.1).calculate(100, 20)).isCloseTo(2, within(1e-9));
    }

    @Test
    void fixedDoesNotDependOnTradeSize() {
        CommissionModel commission = new FixedCommission(1.5);

        assertThat(commission.calculate(100, 1)).isEqualTo(1.5);
        assertThat(commission.calculate(100, 1000)).isEqualTo(1.5);
    }

    static Stream<CommissionModel> models() {
        return Stream.of(new PercentageCommission(0), new PercentageCommission(0.1), new PercentageCommission(5),
                new FixedCommission(0), new FixedCommission(1), new FixedCommission(25));
    }

    @ParameterizedTest
    @MethodSource("models")
    void affordableQuantityUsesExactlyTheWholeAmount(CommissionModel commission) {
        double price = 37.5;
        double quantity = commission.affordableQuantity(price, 1000);

        assertThat(price * quantity + commission.calculate(price, quantity)).isCloseTo(1000, within(1e-9));
    }

    @Test
    void nothingIsAffordableWhenAmountDoesNotCoverTheFixedFee() {
        assertThat(new FixedCommission(10).affordableQuantity(100, 10)).isZero();
        assertThat(new FixedCommission(10).affordableQuantity(100, 4)).isZero();
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.1, 100, Double.NaN})
    void rejectsInvalidPercentage(double percent) {
        assertThatIllegalArgumentException().isThrownBy(() -> new PercentageCommission(percent));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsInvalidFixedFee(double fee) {
        assertThatIllegalArgumentException().isThrownBy(() -> new FixedCommission(fee));
    }
}
