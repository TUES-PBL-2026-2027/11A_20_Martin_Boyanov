package com.stratlab.app.entity;

import jakarta.persistence.Embeddable;
import java.time.LocalDate;

/** Съставният ключ на {@code equity_points}: backtest и дата. */
@Embeddable
public record EquityPointId(Long backtestId, LocalDate pointDate) {
}
