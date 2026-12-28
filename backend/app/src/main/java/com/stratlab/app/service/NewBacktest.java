package com.stratlab.app.service;

import com.stratlab.app.entity.CommissionKind;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * Заявка за нов backtest. Стратегията се задава по един от двата начина: чрез запазена настройка
 * ({@code strategyConfigId}) или направо с {@code strategyCode} и {@code parameters}.
 */
public record NewBacktest(
        Long assetId,
        Long strategyConfigId,
        String strategyCode,
        Map<String, ? extends Number> parameters,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal initialCapital,
        CommissionKind commissionKind,
        BigDecimal commissionValue) {
}
