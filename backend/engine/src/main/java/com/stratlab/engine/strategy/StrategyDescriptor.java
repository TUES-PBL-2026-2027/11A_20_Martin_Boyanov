package com.stratlab.engine.strategy;

import java.util.List;

/** Стратегия, която може да се избере: кодът ѝ и параметрите, които приема. */
public record StrategyDescriptor(String code, List<ParameterSpec> parameters) {
}
