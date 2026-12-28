package com.stratlab.engine.strategy;

import com.stratlab.engine.indicator.Indicator;
import com.stratlab.engine.marketdata.Bar;
import com.stratlab.engine.portfolio.Order;
import java.util.List;

/**
 * Общото за всички стратегии. {@link #onBar} е Template Method: редът на стъпките е един и същ,
 * а наследниците казват само кои са индикаторите им и какво решават ({@link #decide}).
 */
public abstract class AbstractStrategy implements Strategy {

    /** Под една стотинка не се купува: такъв остатък идва само от закръглянето на double. */
    private static final double MIN_PURCHASE = 0.01;

    protected final StrategyParameters params;
    private final String code;
    private final List<ParameterSpec> parameterSpecs;

    /** @throws IllegalArgumentException ако параметрите не отговарят на описанието */
    protected AbstractStrategy(String code, List<ParameterSpec> parameterSpecs, StrategyParameters params) {
        this.code = code;
        this.parameterSpecs = List.copyOf(parameterSpecs);
        this.params = params.resolve(this.parameterSpecs);
    }

    @Override
    public final String getCode() {
        return code;
    }

    @Override
    public final List<ParameterSpec> getParameterSpecs() {
        return parameterSpecs;
    }

    @Override
    public final StrategyParameters getParameters() {
        return params;
    }

    @Override
    public final void onBar(Bar bar, StrategyContext context) {
        boolean ready = true;
        for (Indicator indicator : indicators()) {
            indicator.update(bar.close());
            ready &= indicator.isReady();
        }
        if (ready) {
            decide(bar, context);
        }
    }

    /** Индикаторите, които се обновяват всеки ден. По подразбиране няма. */
    protected List<Indicator> indicators() {
        return List.of();
    }

    /** Решението за деня. Вика се само когато всички индикатори са готови. */
    protected abstract void decide(Bar bar, StrategyContext context);

    /** Нареждане за покупка с наличните пари, но за не повече от {@code maxAmount}. */
    protected static void buy(double maxAmount, StrategyContext context) {
        double amount = Math.min(maxAmount, context.portfolio().cash());
        if (amount >= MIN_PURCHASE) {
            context.submit(Order.buyWithCash(amount));
        }
    }

    /** Ако няма отворена позиция, купува с всички пари. */
    protected static void openPosition(StrategyContext context) {
        if (!context.portfolio().position().isOpen()) {
            buy(context.portfolio().cash(), context);
        }
    }

    /** Ако има отворена позиция, продава я цялата. */
    protected static void closePosition(StrategyContext context) {
        if (context.portfolio().position().isOpen()) {
            context.submit(Order.sellAll());
        }
    }
}
