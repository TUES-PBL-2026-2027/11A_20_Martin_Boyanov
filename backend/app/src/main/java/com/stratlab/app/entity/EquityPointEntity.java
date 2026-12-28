package com.stratlab.app.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Точка от кривата на капитала. */
@Entity
@Table(name = "equity_points")
public class EquityPointEntity {

    @EmbeddedId
    private EquityPointId id;

    @Column(nullable = false)
    private BigDecimal equity;

    protected EquityPointEntity() {
    }

    public EquityPointEntity(EquityPointId id, BigDecimal equity) {
        this.id = id;
        this.equity = equity;
    }

    public LocalDate getPointDate() {
        return id.pointDate();
    }

    public BigDecimal getEquity() {
        return equity;
    }
}
