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
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;

/** Запазена от потребителя настройка на стратегия, напр. „моят SMA 20/100“. */
@Entity
@Table(name = "strategy_configs")
public class StrategyConfigEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", updatable = false)
    private UserEntity user;

    @Column(nullable = false)
    private String strategyCode;

    @Column(nullable = false)
    private String name;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private Map<String, Number> parameters;

    @Generated
    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    /** Обновява се от тригера {@code trg_strategy_configs_updated_at}. */
    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(insertable = false, updatable = false)
    private Instant updatedAt;

    protected StrategyConfigEntity() {
    }

    public StrategyConfigEntity(UserEntity user, String strategyCode, String name, Map<String, Number> parameters) {
        this.user = user;
        this.strategyCode = strategyCode;
        this.name = name;
        this.parameters = parameters;
    }

    public void update(String newStrategyCode, String newName, Map<String, Number> newParameters) {
        this.strategyCode = newStrategyCode;
        this.name = newName;
        this.parameters = newParameters;
    }

    public Long getId() {
        return id;
    }

    public UserEntity getUser() {
        return user;
    }

    public String getStrategyCode() {
        return strategyCode;
    }

    public String getName() {
        return name;
    }

    public Map<String, Number> getParameters() {
        return parameters;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
