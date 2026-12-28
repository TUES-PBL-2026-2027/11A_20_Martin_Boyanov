package com.stratlab.app.entity;

import jakarta.persistence.Embeddable;

/** Съставният ключ на {@code comparison_items}: сравнение и backtest. */
@Embeddable
public record ComparisonItemId(Long comparisonId, Long backtestId) {
}
