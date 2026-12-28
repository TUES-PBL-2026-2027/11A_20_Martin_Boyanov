package com.stratlab.engine.strategy;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Стойностите на параметрите по име, напр. {@code fast = 20, slow = 100}. Не се променят след създаване. */
public final class StrategyParameters {

    private static final StrategyParameters EMPTY = new StrategyParameters(Map.of());

    private final Map<String, Double> values;

    private StrategyParameters(Map<String, Double> values) {
        this.values = values;
    }

    /** Без зададени стойности: стратегията ще ползва тези по подразбиране. */
    public static StrategyParameters empty() {
        return EMPTY;
    }

    public static StrategyParameters of(Map<String, ? extends Number> values) {
        Map<String, Double> copy = new LinkedHashMap<>();
        values.forEach((name, value) -> {
            if (value == null) {
                throw new IllegalArgumentException("Параметърът " + name + " няма стойност");
            }
            copy.put(name, value.doubleValue());
        });
        return new StrategyParameters(Collections.unmodifiableMap(copy));
    }

    /**
     * Проверява стойностите спрямо описанието и допълва липсващите с тези по подразбиране.
     *
     * @throws IllegalArgumentException при непознат параметър или непозволена стойност
     */
    StrategyParameters resolve(List<ParameterSpec> specs) {
        Map<String, Double> unknown = new LinkedHashMap<>(values);
        Map<String, Double> resolved = new LinkedHashMap<>();
        for (ParameterSpec spec : specs) {
            Double given = unknown.remove(spec.name());
            double value = given == null ? spec.defaultValue() : given;
            spec.validate(value);
            resolved.put(spec.name(), value);
        }
        if (!unknown.isEmpty()) {
            throw new IllegalArgumentException("Непознати параметри: " + String.join(", ", unknown.keySet()));
        }
        return new StrategyParameters(Collections.unmodifiableMap(resolved));
    }

    public double getDouble(String name) {
        Double value = values.get(name);
        if (value == null) {
            throw new IllegalArgumentException("Няма параметър " + name);
        }
        return value;
    }

    /** За параметри от тип INTEGER; {@link #resolve} вече е проверил, че стойността е цяла. */
    public int getInt(String name) {
        return (int) getDouble(name);
    }

    public Map<String, Double> asMap() {
        return values;
    }

    @Override
    public String toString() {
        return values.toString();
    }
}
