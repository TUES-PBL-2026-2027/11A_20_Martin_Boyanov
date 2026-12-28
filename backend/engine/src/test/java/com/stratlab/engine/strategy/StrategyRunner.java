package com.stratlab.engine.strategy;

import com.stratlab.engine.commission.FixedCommission;
import com.stratlab.engine.marketdata.Bar;
import com.stratlab.engine.portfolio.Order;
import com.stratlab.engine.portfolio.Portfolio;
import com.stratlab.engine.portfolio.PortfolioView;
import com.stratlab.engine.portfolio.Trade;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Подава цени на стратегия и изпълнява нарежданията ѝ на следващия ден, без комисионна.
 * Всички цени за деня са равни, за да се смята лесно на ръка.
 */
final class StrategyRunner implements StrategyContext {

    private final Strategy strategy;
    private final Portfolio portfolio;
    private final List<Order> pending = new ArrayList<>();
    private final List<Trade> trades = new ArrayList<>();
    private Bar currentBar;

    StrategyRunner(Strategy strategy, double initialCash) {
        this.strategy = strategy;
        this.portfolio = new Portfolio(initialCash, new FixedCommission(0));
    }

    /** Един календарен ден с дадената цена. */
    void day(LocalDate date, double price) {
        for (Order order : pending) {
            trades.add(portfolio.execute(order, price, date));
        }
        pending.clear();
        currentBar = new Bar(date, price, price, price, price, 1);
        strategy.onBar(currentBar, this);
    }

    /** Последователни дни от 1.01.2024 нататък. */
    StrategyRunner days(double... prices) {
        for (int i = 0; i < prices.length; i++) {
            day(LocalDate.of(2024, 1, 1).plusDays(i), prices[i]);
        }
        return this;
    }

    List<Trade> trades() {
        return trades;
    }

    /** Нарежданията от последния ден, които още не са изпълнени. */
    List<Order> pending() {
        return pending;
    }

    @Override
    public PortfolioView portfolio() {
        return portfolio;
    }

    @Override
    public Bar currentBar() {
        return currentBar;
    }

    @Override
    public void submit(Order order) {
        pending.add(order);
    }
}
