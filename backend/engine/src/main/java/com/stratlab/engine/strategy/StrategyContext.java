package com.stratlab.engine.strategy;

import com.stratlab.engine.marketdata.Bar;
import com.stratlab.engine.portfolio.Order;
import com.stratlab.engine.portfolio.PortfolioView;

/** Всичко, което една стратегия вижда и може да направи в дадения ден. */
public interface StrategyContext {

    PortfolioView portfolio();

    Bar currentBar();

    /** Подава нареждане. То се изпълнява чак на цената на отваряне в следващия ден. */
    void submit(Order order);
}
