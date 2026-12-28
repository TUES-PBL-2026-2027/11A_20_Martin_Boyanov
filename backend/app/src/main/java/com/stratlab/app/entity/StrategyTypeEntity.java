package com.stratlab.app.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Map;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Ред от каталога на стратегиите. Попълва се само от миграция, затова тук е само за четене. */
@Entity
@Immutable
@Table(name = "strategy_types")
public class StrategyTypeEntity {

    @Id
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String description;

    /** За всеки параметър: тип, min, max и default. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private Map<String, Map<String, Object>> parameterSchema;

    protected StrategyTypeEntity() {
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Map<String, Map<String, Object>> getParameterSchema() {
        return parameterSchema;
    }
}
