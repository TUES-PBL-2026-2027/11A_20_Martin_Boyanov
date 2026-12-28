package com.stratlab.app.entity;

import jakarta.persistence.Embeddable;
import java.time.LocalDate;

/** Съставният ключ на {@code price_bars}: актив и дата. */
@Embeddable
public record PriceBarId(Long assetId, LocalDate barDate) {
}
