package com.stratlab.app.entity;

import com.stratlab.engine.montecarlo.Histogram;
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
import java.time.Instant;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Monte Carlo симулация върху завършен backtest: задача в опашката и резултатът ѝ. */
@Entity
@Table(name = "monte_carlo_runs")
public class MonteCarloRunEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "backtest_id", updatable = false)
    private BacktestEntity backtest;

    @Column(nullable = false, updatable = false)
    private int simulations;

    @Column(nullable = false, updatable = false)
    private int horizonDays;

    /** С него резултатът може да се повтори. */
    @Column(nullable = false, updatable = false)
    private long randomSeed;

    @Generated
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(insertable = false, updatable = false, columnDefinition = "job_status")
    private JobStatus status;

    private BigDecimal p5;

    private BigDecimal p50;

    private BigDecimal p95;

    private BigDecimal probLoss;

    @JdbcTypeCode(SqlTypes.JSON)
    private Histogram histogram;

    @Column(insertable = false, updatable = false)
    private String errorMessage;

    @Generated
    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    @Column(insertable = false, updatable = false)
    private Instant startedAt;

    @Column(insertable = false, updatable = false)
    private Instant finishedAt;

    protected MonteCarloRunEntity() {
    }

    public MonteCarloRunEntity(BacktestEntity backtest, int simulations, int horizonDays, long randomSeed) {
        this.backtest = backtest;
        this.simulations = simulations;
        this.horizonDays = horizonDays;
        this.randomSeed = randomSeed;
    }

    public void setResult(BigDecimal p5, BigDecimal p50, BigDecimal p95, BigDecimal probLoss, Histogram histogram) {
        this.p5 = p5;
        this.p50 = p50;
        this.p95 = p95;
        this.probLoss = probLoss;
        this.histogram = histogram;
    }

    public Long getId() {
        return id;
    }

    public BacktestEntity getBacktest() {
        return backtest;
    }

    public int getSimulations() {
        return simulations;
    }

    public int getHorizonDays() {
        return horizonDays;
    }

    public long getRandomSeed() {
        return randomSeed;
    }

    public JobStatus getStatus() {
        return status;
    }

    public BigDecimal getP5() {
        return p5;
    }

    public BigDecimal getP50() {
        return p50;
    }

    public BigDecimal getP95() {
        return p95;
    }

    public BigDecimal getProbLoss() {
        return probLoss;
    }

    public Histogram getHistogram() {
        return histogram;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }
}
