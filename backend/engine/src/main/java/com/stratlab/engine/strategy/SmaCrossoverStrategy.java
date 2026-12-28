package com.stratlab.engine.strategy;

import com.stratlab.engine.indicator.Indicator;
import com.stratlab.engine.indicator.SimpleMovingAverage;
import com.stratlab.engine.marketdata.Bar;
import java.util.List;

/**
 * Пресичане на пълзящи средни: купува, когато бързата средна мине над бавната, и продава,
 * когато падне под нея.
 */
public final class SmaCrossoverStrategy extends AbstractStrategy {

    public static final String CODE = "SMA_CROSSOVER";

    private static final List<ParameterSpec> SPECS = List.of(
            ParameterSpec.integer("fast", 2, 200, 50),
            ParameterSpec.integer("slow", 5, 400, 200));

    private final SimpleMovingAverage fast;
    private final SimpleMovingAverage slow;
    private int previousSide;

    public SmaCrossoverStrategy(StrategyParameters params) {
        super(CODE, SPECS, params);
        int fastPeriod = this.params.getInt("fast");
        int slowPeriod = this.params.getInt("slow");
        if (fastPeriod >= slowPeriod) {
            throw new IllegalArgumentException("Бързият период трябва да е по-малък от бавния: "
                    + fastPeriod + " и " + slowPeriod);
        }
        this.fast = new SimpleMovingAverage(fastPeriod);
        this.slow = new SimpleMovingAverage(slowPeriod);
    }

    @Override
    protected List<Indicator> indicators() {
        return List.of(fast, slow);
    }

    @Override
    protected void decide(Bar bar, StrategyContext context) {
        int side = Double.compare(fast.value(), slow.value());   // > 0: бързата е отгоре
        if (side == 0) {
            return;   // само се допират: чакаме да се види на коя страна ще излязат
        }
        // Пресичане има само ако преди са били обратно. Първия път просто запомняме кой е отгоре.
        if (previousSide < 0 && side > 0) {
            openPosition(context);
        } else if (previousSide > 0 && side < 0) {
            closePosition(context);
        }
        previousSide = side;
    }
}
