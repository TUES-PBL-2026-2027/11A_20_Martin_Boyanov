package com.stratlab.engine.strategy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StrategyFactoryTest {

    private final StrategyFactory factory = new StrategyFactory();

    @Test
    void offersTheFourStrategies() {
        assertThat(factory.available()).extracting(StrategyDescriptor::code)
                .containsExactly("BUY_AND_HOLD", "DCA", "SMA_CROSSOVER", "RSI_MEAN_REVERSION");
    }

    @Test
    void createsANewStrategyEveryTime() {
        for (StrategyDescriptor descriptor : factory.available()) {
            Strategy first = factory.create(descriptor.code(), StrategyParameters.empty());
            Strategy second = factory.create(descriptor.code(), StrategyParameters.empty());

            assertThat(first.getCode()).isEqualTo(descriptor.code());
            assertThat(first.getParameterSpecs()).isEqualTo(descriptor.parameters());
            assertThat(second).isNotSameAs(first);
        }
    }

    @Test
    void rejectsUnknownStrategy() {
        assertInvalid("MAGIC", Map.of(), "MAGIC");
        assertInvalid(null, Map.of(), "null");
    }

    @Test
    void rejectsUnknownParameters() {
        assertInvalid("BUY_AND_HOLD", Map.of("amount", 1), "amount");
        assertInvalid("SMA_CROSSOVER", Map.of("fats", 20), "fats");
    }

    @Test
    void rejectsValuesOutsideTheLimits() {
        assertInvalid("DCA", Map.of("amount", 0.5), "поне 1");
        assertInvalid("DCA", Map.of("amount", Double.POSITIVE_INFINITY), "amount");
        assertInvalid("DCA", Map.of("amount", Double.NaN), "amount");
        assertInvalid("DCA", Map.of("intervalDays", 366), "от 1 до 365");
        assertInvalid("SMA_CROSSOVER", Map.of("fast", 1), "от 2 до 200");
        assertInvalid("RSI_MEAN_REVERSION", Map.of("overbought", 99.5), "от 50 до 99");
    }

    @Test
    void rejectsFractionsForIntegerParameters() {
        assertInvalid("SMA_CROSSOVER", Map.of("fast", 20.5), "цяло число");
    }

    @Test
    void rejectsMissingValue() {
        Map<String, Integer> values = new HashMap<>();
        values.put("fast", null);

        assertThatIllegalArgumentException().isThrownBy(() -> StrategyParameters.of(values));
    }

    @Test
    void fastPeriodMustBeShorterThanSlow() {
        assertInvalid("SMA_CROSSOVER", Map.of("fast", 100, "slow", 100), "Бързият период");
        assertInvalid("SMA_CROSSOVER", Map.of("fast", 100, "slow", 20), "Бързият период");
        // Само slow: проверява се и спрямо стойността по подразбиране на fast (50).
        assertInvalid("SMA_CROSSOVER", Map.of("slow", 30), "Бързият период");
    }

    @Test
    void oversoldMustBeBelowOverbought() {
        assertInvalid("RSI_MEAN_REVERSION", Map.of("oversold", 50, "overbought", 50), "Долният праг");
    }

    @Test
    void missingParametersGetTheirDefaults() {
        StrategyParameters resolved = StrategyParameters.of(Map.of("slow", 100)).resolve(List.of(
                ParameterSpec.integer("fast", 2, 200, 50), ParameterSpec.integer("slow", 5, 400, 200)));

        assertThat(resolved.asMap()).isEqualTo(Map.of("fast", 50.0, "slow", 100.0));
        assertThat(resolved.getInt("fast")).isEqualTo(50);
    }

    private void assertInvalid(String code, Map<String, ? extends Number> params, String messagePart) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> factory.create(code, StrategyParameters.of(params)))
                .withMessageContaining(messagePart);
    }
}
