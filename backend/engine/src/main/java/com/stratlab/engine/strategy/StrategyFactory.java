package com.stratlab.engine.strategy;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Създава стратегия по код и параметри. Нова стратегия се добавя с нов клас и един ред
 * {@code register(...)} в конструктора.
 */
public final class StrategyFactory {

    private final Map<String, Function<StrategyParameters, Strategy>> registry = new LinkedHashMap<>();

    public StrategyFactory() {
        register(BuyAndHoldStrategy::new);
        register(DcaStrategy::new);
        register(SmaCrossoverStrategy::new);
        register(RsiMeanReversionStrategy::new);
    }

    private void register(Function<StrategyParameters, Strategy> constructor) {
        String code = constructor.apply(StrategyParameters.empty()).getCode();
        if (registry.putIfAbsent(code, constructor) != null) {
            throw new IllegalStateException("Стратегията " + code + " е регистрирана два пъти");
        }
    }

    /**
     * Всяко извикване връща нова стратегия, защото стратегиите пазят състояние.
     *
     * @throws IllegalArgumentException при непознат код или непозволени параметри
     */
    public Strategy create(String code, StrategyParameters params) {
        Function<StrategyParameters, Strategy> constructor = registry.get(code);
        if (constructor == null) {
            throw new IllegalArgumentException("Непозната стратегия: " + code);
        }
        return constructor.apply(params);
    }

    public List<StrategyDescriptor> available() {
        return registry.values().stream()
                .map(constructor -> constructor.apply(StrategyParameters.empty()))
                .map(strategy -> new StrategyDescriptor(strategy.getCode(), strategy.getParameterSpecs()))
                .toList();
    }
}
