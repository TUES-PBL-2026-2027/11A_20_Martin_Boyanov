package com.stratlab.app.service;

import com.stratlab.app.entity.CommissionKind;
import com.stratlab.engine.commission.CommissionModel;
import com.stratlab.engine.commission.FixedCommission;
import com.stratlab.engine.commission.PercentageCommission;
import java.math.BigDecimal;

/** Превръща комисионната от базата в модел на engine. */
public final class Commissions {

    private Commissions() {
    }

    /** @throws IllegalArgumentException ако стойността не е позволена */
    public static CommissionModel toModel(CommissionKind kind, BigDecimal value) {
        return switch (kind) {
            case PERCENT -> new PercentageCommission(value.doubleValue());
            case FIXED -> new FixedCommission(value.doubleValue());
        };
    }
}
