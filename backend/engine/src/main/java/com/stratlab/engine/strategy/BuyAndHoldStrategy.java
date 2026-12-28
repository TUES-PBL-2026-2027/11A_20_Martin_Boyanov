package com.stratlab.engine.strategy;

import com.stratlab.engine.marketdata.Bar;
import java.util.List;

/** „Купи и дръж“: купува с целия капитал в първия ден. Еталонът, с който се сравняват останалите. */
public final class BuyAndHoldStrategy extends AbstractStrategy {

    public static final String CODE = "BUY_AND_HOLD";

    private boolean ordered;

    public BuyAndHoldStrategy(StrategyParameters params) {
        super(CODE, List.of(), params);
    }

    @Override
    protected void decide(Bar bar, StrategyContext context) {
        if (!ordered) {
            openPosition(context);
            ordered = true;
        }
    }
}
