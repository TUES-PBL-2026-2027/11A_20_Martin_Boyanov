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
import java.time.LocalDate;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Зареждане на цени за един актив и период. Самото сваляне е за следващата фаза. */
@Entity
@Table(name = "ingestion_runs")
public class IngestionRunEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", updatable = false)
    private AssetEntity asset;

    @Column(nullable = false, updatable = false)
    private LocalDate fromDate;

    @Column(nullable = false, updatable = false)
    private LocalDate toDate;

    @Generated
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(insertable = false, updatable = false, columnDefinition = "job_status")
    private JobStatus status;

    @Column(insertable = false, updatable = false)
    private Integer rowsInserted;

    @Column(insertable = false, updatable = false)
    private String errorMessage;

    @Generated
    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    @Column(insertable = false, updatable = false)
    private Instant startedAt;

    @Column(insertable = false, updatable = false)
    private Instant finishedAt;

    protected IngestionRunEntity() {
    }

    public IngestionRunEntity(AssetEntity asset, LocalDate fromDate, LocalDate toDate) {
        this.asset = asset;
        this.fromDate = fromDate;
        this.toDate = toDate;
    }

    public Long getId() {
        return id;
    }

    public AssetEntity getAsset() {
        return asset;
    }

    public LocalDate getFromDate() {
        return fromDate;
    }

    public LocalDate getToDate() {
        return toDate;
    }

    public JobStatus getStatus() {
        return status;
    }

    public Integer getRowsInserted() {
        return rowsInserted;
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
