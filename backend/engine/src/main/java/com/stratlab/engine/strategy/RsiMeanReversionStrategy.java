package com.stratlab.engine.strategy;

import com.stratlab.engine.indicator.Indicator;
import com.stratlab.engine.indicator.RelativeStrengthIndex;
import com.stratlab.engine.marketdata.Bar;
import java.util.List;

/**
 * Връщане към средното: купува, когато RSI е под долния праг (активът е „препродаден“), и продава,
 * когато е над горния („прекупен“).
 */
public final class RsiMeanReversionStrategy extends AbstractStrategy {

    public static final String CODE = "RSI_MEAN_REVERSION";

    private static final List<ParameterSpec> SPECS = List.of(
            ParameterSpec.integer("period", 2, 50, 14),
            ParameterSpec.number("oversold", 1, 50, 30),
            ParameterSpec.number("overbought", 50, 99, 70));

    private final RelativeStrengthIndex rsi;
    private final double oversold;
    private final double overbought;

    public RsiMeanReversionStrategy(StrategyParameters params) {
        super(CODE, SPECS, params);
        this.rsi = new RelativeStrengthIndex(this.params.getInt("period"));
        this.oversold = this.params.getDouble("oversold");
        this.overbought = this.params.getDouble("overbought");
        if (!(oversold < overbought)) {
            throw new IllegalArgumentException("Долният праг трябва да е под горния: "
                    + oversold + " и " + overbought);
        }
    }

    @Override
    protected List<Indicator> indicators() {
        return List.of(rsi);
    }

    @Override
    protected void decide(Bar bar, StrategyContext context) {
        double value = rsi.value();
        if (value < oversold) {
            openPosition(context);
        } else if (value > overbought) {
            closePosition(context);
        }
    }
}
