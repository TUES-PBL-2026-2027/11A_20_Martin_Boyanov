package com.stratlab.engine.strategy;

import java.util.Objects;

/**
 * Описание на един параметър на стратегия: тип, граници и стойност по подразбиране.
 * Когато няма горна граница, {@code max} е безкрайност.
 */
public record ParameterSpec(String name, Type type, double min, double max, double defaultValue) {

    public enum Type {
        INTEGER,
        NUMBER
    }

    public ParameterSpec {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(type, "type");
        check(name, type, min, max, defaultValue);
    }

    public static ParameterSpec integer(String name, int min, int max, int defaultValue) {
        return new ParameterSpec(name, Type.INTEGER, min, max, defaultValue);
    }

    public static ParameterSpec number(String name, double min, double max, double defaultValue) {
        return new ParameterSpec(name, Type.NUMBER, min, max, defaultValue);
    }

    /** Число само с долна граница. */
    public static ParameterSpec numberFrom(String name, double min, double defaultValue) {
        return new ParameterSpec(name, Type.NUMBER, min, Double.POSITIVE_INFINITY, defaultValue);
    }

    public boolean hasMax() {
        return max < Double.POSITIVE_INFINITY;
    }

    /** @throws IllegalArgumentException ако стойността не е позволена */
    public void validate(double value) {
        check(name, type, min, max, value);
    }

    private static void check(String name, Type type, double min, double max, double value) {
        if (!(value >= min && value <= max && value < Double.POSITIVE_INFINITY)) {
            String range = max < Double.POSITIVE_INFINITY
                    ? "от " + format(min) + " до " + format(max)
                    : "поне " + format(min);
            throw new IllegalArgumentException(
                    "Параметърът " + name + " трябва да е " + range + ", а е " + format(value));
        }
        if (type == Type.INTEGER && value != Math.rint(value)) {
            throw new IllegalArgumentException("Параметърът " + name + " трябва да е цяло число, а е " + value);
        }
    }

    private static String format(double value) {
        return value == Math.rint(value) && Math.abs(value) < 1e15
                ? String.valueOf((long) value)
                : String.valueOf(value);
    }
}
