package com.stratlab.app.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

/** Един backtest в сравнение (връзката M:N). */
@Entity
@Table(name = "comparison_items")
public class ComparisonItemEntity {

    @EmbeddedId
    private ComparisonItemId id;

    @MapsId("comparisonId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comparison_id")
    private ComparisonEntity comparison;

    @MapsId("backtestId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "backtest_id")
    private BacktestEntity backtest;

    /**
     * Участва в двата съставни външни ключа. Така самата база не позволява в сравнението да
     * влезе backtest на друг потребител.
     */
    @Column(nullable = false, updatable = false)
    private Long userId;

    @Column(nullable = false)
    private short position;

    protected ComparisonItemEntity() {
    }

    ComparisonItemEntity(ComparisonEntity comparison, BacktestEntity backtest, int position) {
        this.id = new ComparisonItemId(comparison.getId(), backtest.getId());
        this.comparison = comparison;
        this.backtest = backtest;
        this.userId = comparison.getUser().getId();
        this.position = (short) position;
    }

    public BacktestEntity getBacktest() {
        return backtest;
    }

    public short getPosition() {
        return position;
    }
}
