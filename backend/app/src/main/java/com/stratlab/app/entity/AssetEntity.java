package com.stratlab.app.entity;

import com.stratlab.engine.marketdata.AssetType;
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
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Акция, ETF или криптовалута. */
@Entity
@Table(name = "assets")
public class AssetEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String symbol;

    @Column(nullable = false)
    private String name;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "asset_type")
    private AssetType type;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "data_source")
    private DataSource source;

    @Column(nullable = false)
    private String currency;

    /** Само следените активи се обновяват автоматично. */
    @Column(name = "is_tracked", nullable = false)
    private boolean tracked = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "added_by")
    private UserEntity addedBy;

    @Generated
    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    protected AssetEntity() {
    }

    public AssetEntity(String symbol, String name, AssetType type, DataSource source, String currency,
                       UserEntity addedBy) {
        this.symbol = symbol;
        this.name = name;
        this.type = type;
        this.source = source;
        this.currency = currency;
        this.addedBy = addedBy;
    }

    public Long getId() {
        return id;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getName() {
        return name;
    }

    public AssetType getType() {
        return type;
    }

    public DataSource getSource() {
        return source;
    }

    public String getCurrency() {
        return currency;
    }

    public boolean isTracked() {
        return tracked;
    }

    public UserEntity getAddedBy() {
        return addedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
