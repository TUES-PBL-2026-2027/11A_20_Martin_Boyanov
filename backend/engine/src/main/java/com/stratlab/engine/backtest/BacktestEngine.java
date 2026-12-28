package com.stratlab.engine.backtest;

import com.stratlab.engine.marketdata.Bar;
import com.stratlab.engine.portfolio.Order;
import com.stratlab.engine.portfolio.OrderRejectedException;
import com.stratlab.engine.portfolio.Portfolio;
import com.stratlab.engine.portfolio.PortfolioView;
import com.stratlab.engine.portfolio.Trade;
import com.stratlab.engine.strategy.StrategyContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Пуска стратегия върху исторически цени, ден по ден. Не знае коя е стратегията и сам не пази
 * състояние, затова един двигател може да се ползва многократно.
 */
public final class BacktestEngine {

    public BacktestResult run(BacktestRequest request) {
        return new Run(request).execute();
    }

    /** Състоянието на един backtest. То е и всичко, което стратегията вижда. */
    private static final class Run implements StrategyContext {

        private final BacktestRequest request;
        private final Portfolio portfolio;
        private final List<Trade> trades = new ArrayList<>();
        private final List<EquityPoint> equity = new ArrayList<>();
        private List<Order> pending = new ArrayList<>();
        private Bar currentBar;

        Run(BacktestRequest request) {
            this.request = request;
            this.portfolio = new Portfolio(request.initialCapital(), request.commission());
        }

        BacktestResult execute() {
            for (Bar bar : request.series().bars()) {
                currentBar = bar;
                // Редът е важен: решението от ден t се изпълнява чак на отварянето на ден t+1,
                // а стратегията получава деня, след като вчерашните ѝ нареждания са минали.
                executePending(bar);
                request.strategy().onBar(bar, this);
                equity.add(new EquityPoint(bar.date(), portfolio.equity(bar.close())));
            }
            // Нарежданията от последния ден остават неизпълнени: няма следващо отваряне.
            return new BacktestResult(request.assetType(), new EquityCurve(equity), trades);
        }

        private void executePending(Bar bar) {
            List<Order> orders = pending;
            pending = new ArrayList<>();
            for (Order order : orders) {
                try {
                    trades.add(portfolio.execute(order, bar.open(), bar.date()));
                } catch (OrderRejectedException e) {
                    // Както при истински брокер: отказаното нареждане се пропуска, а симулацията продължава.
                }
            }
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
            pending.add(Objects.requireNonNull(order, "order"));
        }
    }
}
