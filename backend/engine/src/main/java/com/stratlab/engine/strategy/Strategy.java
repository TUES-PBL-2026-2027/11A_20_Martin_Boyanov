package com.stratlab.engine.strategy;

import com.stratlab.engine.marketdata.Bar;
import java.util.List;

/**
 * Инвестиционна стратегия. Пази състояние (индикатори, дата на последна покупка), затова за всеки
 * backtest се създава нова през {@link StrategyFactory}.
 */
public interface Strategy {

    /** Кодът от таблицата {@code strategy_types}, напр. {@code SMA_CROSSOVER}. */
    String getCode();

    List<ParameterSpec> getParameterSpecs();

    /** Стойностите, с които работи: и подадените, и тези по подразбиране. */
    StrategyParameters getParameters();

    /** Вика се веднъж за всеки ден, в реда на датите. */
    void onBar(Bar bar, StrategyContext context);
}
