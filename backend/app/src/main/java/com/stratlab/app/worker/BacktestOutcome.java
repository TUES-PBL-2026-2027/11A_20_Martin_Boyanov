package com.stratlab.app.worker;

import com.stratlab.engine.backtest.BacktestResult;
import java.util.Map;

/** Всичко, което се записва след един backtest. */
record BacktestOutcome(BacktestResult result, Map<String, Double> metrics) {
}
