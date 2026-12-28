package com.stratlab.engine.strategy;

import com.stratlab.engine.marketdata.Bar;
import java.time.LocalDate;
import java.util.List;

/**
 * Редовни вноски (Dollar-Cost Averaging): купува за една и съща сума на всеки N календарни дни.
 * Ако датата се падне в почивен ден, купува на следващия борсов. Последната покупка е с остатъка.
 */
public final class DcaStrategy extends AbstractStrategy {

    public static final String CODE = "DCA";

    private static final List<ParameterSpec> SPECS = List.of(
            ParameterSpec.numberFrom("amount", 1, 100),
            ParameterSpec.integer("intervalDays", 1, 365, 30));

    private final double amount;
    private final int intervalDays;
    private LocalDate nextPurchase;

    public DcaStrategy(StrategyParameters params) {
        super(CODE, SPECS, params);
        this.amount = this.params.getDouble("amount");
        this.intervalDays = this.params.getInt("intervalDays");
    }

    @Override
    protected void decide(Bar bar, StrategyContext context) {
        if (nextPurchase == null) {
            nextPurchase = bar.date();   // първата вноска е в първия ден
        }
        if (bar.date().isBefore(nextPurchase)) {
            return;
        }
        buy(amount, context);
        // Графикът се брои от предвидената дата, а не от реалната, за да не се измества от почивните дни.
        while (!nextPurchase.isAfter(bar.date())) {
            nextPurchase = nextPurchase.plusDays(intervalDays);
        }
    }
}
