package com.stratlab.engine.backtest;

import com.stratlab.engine.marketdata.AssetType;
import com.stratlab.engine.portfolio.Trade;
import java.util.List;
import java.util.Objects;

/** Резултатът от един backtest: кривата на капитала и сделките. От него се смятат метриките. */
public record BacktestResult(AssetType assetType, EquityCurve equityCurve, List<Trade> trades) {

    public BacktestResult {
        Objects.requireNonNull(assetType, "assetType");
        Objects.requireNonNull(equityCurve, "equityCurve");
        trades = List.copyOf(trades);
    }
}
