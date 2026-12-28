package com.stratlab.app.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** Метриките на завършен backtest. Връзка 1:1 със споделен първичен ключ. */
@Entity
@Table(name = "backtest_metrics")
public class BacktestMetricsEntity {

    @Id
    private Long backtestId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "backtest_id")
    private BacktestEntity backtest;

    @Column(nullable = false)
    private BigDecimal finalEquity;

    @Column(nullable = false)
    private BigDecimal totalReturn;

    @Column(nullable = false)
    private BigDecimal cagr;

    @Column(nullable = false)
    private BigDecimal maxDrawdown;

    @Column(nullable = false)
    private BigDecimal volatility;

    /** Празно, ако волатилността е 0. */
    private BigDecimal sharpe;

    @Column(nullable = false)
    private int tradesCount;

    /** Празно, ако няма затворени сделки. */
    private BigDecimal winRate;

    protected BacktestMetricsEntity() {
    }

    public BacktestMetricsEntity(BacktestEntity backtest, BigDecimal finalEquity, BigDecimal totalReturn,
                                 BigDecimal cagr, BigDecimal maxDrawdown, BigDecimal volatility, BigDecimal sharpe,
                                 int tradesCount, BigDecimal winRate) {
        this.backtest = backtest;
        this.finalEquity = finalEquity;
        this.totalReturn = totalReturn;
        this.cagr = cagr;
        this.maxDrawdown = maxDrawdown;
        this.volatility = volatility;
        this.sharpe = sharpe;
        this.tradesCount = tradesCount;
        this.winRate = winRate;
    }

    public Long getBacktestId() {
        return backtestId;
    }

    public BigDecimal getFinalEquity() {
        return finalEquity;
    }

    public BigDecimal getTotalReturn() {
        return totalReturn;
    }

    public BigDecimal getCagr() {
        return cagr;
    }

    public BigDecimal getMaxDrawdown() {
        return maxDrawdown;
    }

    public BigDecimal getVolatility() {
        return volatility;
    }

    public BigDecimal getSharpe() {
        return sharpe;
    }

    public int getTradesCount() {
        return tradesCount;
    }

    public BigDecimal getWinRate() {
        return winRate;
    }
}
