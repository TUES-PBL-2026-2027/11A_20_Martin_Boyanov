package com.stratlab.app.entity;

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
import java.time.LocalDate;
import java.util.Map;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Един backtest: едновременно задача в опашката и описание на това, което е пуснато.
 * Новият винаги е {@code QUEUED}. Статусът и времената се сменят само със заявки в базата, за да са
 * всички по нейния часовник, затова тук са само за четене.
 */
@Entity
@Table(name = "backtests")
public class BacktestEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", updatable = false)
    private UserEntity user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", updatable = false)
    private AssetEntity asset;

    /** От коя запазена настройка е пуснат. Празно, ако няма такава или вече е изтрита. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "strategy_config_id", updatable = false)
    private StrategyConfigEntity strategyConfig;

    @Column(nullable = false, updatable = false)
    private String strategyCode;

    /** Снимка на параметрите при пускането: по-късна промяна на настройката не я засяга. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private Map<String, Number> parameters;

    @Column(nullable = false, updatable = false)
    private LocalDate startDate;

    @Column(nullable = false, updatable = false)
    private LocalDate endDate;

    @Column(nullable = false, updatable = false)
    private BigDecimal initialCapital;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, updatable = false, columnDefinition = "commission_kind")
    private CommissionKind commissionKind;

    /** 0.1 = 0,1% при PERCENT или сума на сделка при FIXED. */
    @Column(nullable = false, updatable = false)
    private BigDecimal commissionValue;

    @Generated
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(insertable = false, updatable = false, columnDefinition = "job_status")
    private JobStatus status;

    @Generated
    @Column(insertable = false, updatable = false)
    private Short attempts;

    @Column(insertable = false, updatable = false)
    private String errorMessage;

    @Generated
    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    @Column(insertable = false, updatable = false)
    private Instant startedAt;

    @Column(insertable = false, updatable = false)
    private Instant finishedAt;

    protected BacktestEntity() {
    }

    public BacktestEntity(UserEntity user, AssetEntity asset, StrategyConfigEntity strategyConfig,
                          String strategyCode, Map<String, Number> parameters, LocalDate startDate, LocalDate endDate,
                          BigDecimal initialCapital, CommissionKind commissionKind, BigDecimal commissionValue) {
        this.user = user;
        this.asset = asset;
        this.strategyConfig = strategyConfig;
        this.strategyCode = strategyCode;
        this.parameters = parameters;
        this.startDate = startDate;
        this.endDate = endDate;
        this.initialCapital = initialCapital;
        this.commissionKind = commissionKind;
        this.commissionValue = commissionValue;
    }

    public Long getId() {
        return id;
    }

    public UserEntity getUser() {
        return user;
    }

    public AssetEntity getAsset() {
        return asset;
    }

    public StrategyConfigEntity getStrategyConfig() {
        return strategyConfig;
    }

    public String getStrategyCode() {
        return strategyCode;
    }

    public Map<String, Number> getParameters() {
        return parameters;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public BigDecimal getInitialCapital() {
        return initialCapital;
    }

    public CommissionKind getCommissionKind() {
        return commissionKind;
    }

    public BigDecimal getCommissionValue() {
        return commissionValue;
    }

    public JobStatus getStatus() {
        return status;
    }

    public Short getAttempts() {
        return attempts;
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
