package com.stratlab.app.worker;

import com.stratlab.engine.backtest.EquityCurve;

/** Данните за една симулация. */
record MonteCarloInput(EquityCurve curve, int simulations, int horizonDays, long seed) {
}
