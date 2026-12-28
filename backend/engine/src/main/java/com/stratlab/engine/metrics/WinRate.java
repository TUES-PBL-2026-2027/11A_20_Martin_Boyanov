package com.stratlab.engine.metrics;

import com.stratlab.engine.backtest.BacktestResult;
import com.stratlab.engine.portfolio.Side;
import com.stratlab.engine.portfolio.Trade;
import java.util.OptionalDouble;

/**
 * Дял на печелившите сделки, от 0 до 1. Една затворена сделка е продажба срещу всички покупки
 * след предишната продажба, с комисионните. Докато няма продажба, метриката не е дефинирана.
 */
public final class WinRate implements Metric {

    public static final String NAME = "win_rate";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public OptionalDouble calculate(BacktestResult result) {
        int closed = 0;
        int wins = 0;
        double cost = 0;
        for (Trade trade : result.trades()) {
            double value = trade.price() * trade.quantity();
            if (trade.side() == Side.BUY) {
                cost += value + trade.commission();
            } else {
                closed++;
                if (value - trade.commission() > cost) {
                    wins++;
                }
                cost = 0;   // продажбата винаги е на цялата позиция
            }
        }
        return closed == 0 ? OptionalDouble.empty() : OptionalDouble.of((double) wins / closed);
    }
}
