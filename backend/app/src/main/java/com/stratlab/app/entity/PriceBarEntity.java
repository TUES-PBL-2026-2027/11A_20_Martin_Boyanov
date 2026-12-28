package com.stratlab.app.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Дневна свещ. Таблицата е партиционирана по година, но за приложението това не се вижда. */
@Entity
@Table(name = "price_bars")
public class PriceBarEntity {

    @EmbeddedId
    private PriceBarId id;

    @Column(nullable = false)
    private BigDecimal open;

    @Column(nullable = false)
    private BigDecimal high;

    @Column(nullable = false)
    private BigDecimal low;

    @Column(nullable = false)
    private BigDecimal close;

    @Column(nullable = false)
    private BigDecimal volume;

    protected PriceBarEntity() {
    }

    public PriceBarEntity(PriceBarId id, BigDecimal open, BigDecimal high, BigDecimal low, BigDecimal close,
                          BigDecimal volume) {
        this.id = id;
        this.open = open;
        this.high = high;
        this.low = low;
        this.close = close;
        this.volume = volume;
    }

    public LocalDate getBarDate() {
        return id.barDate();
    }

    public BigDecimal getOpen() {
        return open;
    }

    public BigDecimal getHigh() {
        return high;
    }

    public BigDecimal getLow() {
        return low;
    }

    public BigDecimal getClose() {
        return close;
    }

    public BigDecimal getVolume() {
        return volume;
    }
}
