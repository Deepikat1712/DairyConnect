package com.dairyconnect.dto;

import lombok.Getter;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Getter
public class MonthlyRow {
    private final YearMonth month;
    private int orders;
    private BigDecimal litres = BigDecimal.ZERO;
    private BigDecimal gross = BigDecimal.ZERO;
    private BigDecimal charges = BigDecimal.ZERO;
    private BigDecimal net = BigDecimal.ZERO;

    public MonthlyRow(YearMonth month) { this.month = month; }

    public void add(BigDecimal litres, BigDecimal gross, BigDecimal charges) {
        this.orders++;
        this.litres = this.litres.add(litres);
        this.gross = this.gross.add(gross);
        this.charges = this.charges.add(charges);
        this.net = this.gross.subtract(this.charges);
    }

    public String getLabel() { return month.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)); }
}
