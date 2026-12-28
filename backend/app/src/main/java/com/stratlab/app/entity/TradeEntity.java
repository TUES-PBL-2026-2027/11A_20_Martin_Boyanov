package com.stratlab.app.entity;

import com.stratlab.engine.portfolio.Side;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Сделка от backtest. */
@Entity
@Table(name = "trades")
public class TradeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "backtest_id")
    private BacktestEntity backtest;

    @Column(nullable = false)
    private LocalDate tradeDate;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "trade_side")
    private Side side;

    @Column(nullable = false)
    private BigDecimal price;

    @Column(nullable = false)
    private BigDecimal quantity;

    @Column(nullable = false)
    private BigDecimal commission;

    protected TradeEntity() {
    }

    public TradeEntity(BacktestEntity backtest, LocalDate tradeDate, Side side, BigDecimal price,
                       BigDecimal quantity, BigDecimal commission) {
        this.backtest = backtest;
        this.tradeDate = tradeDate;
        this.side = side;
        this.price = price;
        this.quantity = quantity;
        this.commission = commission;
    }

    public Long getId() {
        return id;
    }

    public LocalDate getTradeDate() {
        return tradeDate;
    }

    public Side getSide() {
        return side;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getCommission() {
        return commission;
    }
}
