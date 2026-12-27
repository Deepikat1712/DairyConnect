package com.dairyconnect.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Money {
    private Money() {}
    public static BigDecimal scale(BigDecimal v) { return v.setScale(2, RoundingMode.HALF_UP); }
    public static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
    /** base * pct / 100, rounded to 2 decimals. Example: percentOf(20, 5) = 1.00 */
    public static BigDecimal percentOf(BigDecimal base, BigDecimal pct) {
        return base.multiply(pct).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }
}
