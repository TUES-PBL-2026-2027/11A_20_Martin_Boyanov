package com.stratlab.engine.marketdata;

/** Вид на актива. От него зависи колко дни в годината има цени. */
public enum AssetType {
    STOCK(252),
    ETF(252),
    CRYPTO(365);   // търгува се и през почивните дни

    private final int tradingDaysPerYear;

    AssetType(int tradingDaysPerYear) {
        this.tradingDaysPerYear = tradingDaysPerYear;
    }

    public int tradingDaysPerYear() {
        return tradingDaysPerYear;
    }
}
