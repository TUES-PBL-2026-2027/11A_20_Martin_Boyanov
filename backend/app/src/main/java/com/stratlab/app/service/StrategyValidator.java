package com.stratlab.app.service;

import com.stratlab.engine.strategy.StrategyFactory;
import com.stratlab.engine.strategy.StrategyParameters;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Проверява стратегия и параметри със самия engine, за да няма второ копие на правилата. */
@Component
class StrategyValidator {

    private final StrategyFactory factory;

    StrategyValidator(StrategyFactory factory) {
        this.factory = factory;
    }

    /**
     * Връща пълния набор параметри, включително тези по подразбиране, готов за запис като JSON.
     *
     * @throws InvalidRequestException при непозната стратегия или непозволени параметри
     */
    Map<String, Number> validate(String strategyCode, Map<String, ? extends Number> parameters) {
        try {
            StrategyParameters given = parameters == null
                    ? StrategyParameters.empty()
                    : StrategyParameters.of(parameters);
            return toJsonNumbers(factory.create(strategyCode, given).getParameters());
        } catch (IllegalArgumentException e) {
            throw new InvalidRequestException(e.getMessage());
        }
    }

    /** Целите стойности се записват без дробна част: 20, а не 20.0. */
    private static Map<String, Number> toJsonNumbers(StrategyParameters parameters) {
        Map<String, Number> numbers = new LinkedHashMap<>();
        parameters.asMap().forEach((name, value) -> {
            if (value == Math.rint(value) && Math.abs(value) < Integer.MAX_VALUE) {
                numbers.put(name, value.intValue());
            } else {
                numbers.put(name, value);
            }
        });
        return numbers;
    }
}
