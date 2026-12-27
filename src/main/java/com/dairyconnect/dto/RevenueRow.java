package com.dairyconnect.dto;

import lombok.Getter;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Getter
public class RevenueRow {
    private final YearMonth month;
    private BigDecimal registration = BigDecimal.ZERO;
    private BigDecimal subscription = BigDecimal.ZERO;
    private BigDecimal deliveryCommission = BigDecimal.ZERO;
    private BigDecimal performance = BigDecimal.ZERO;

    public RevenueRow(YearMonth month) { this.month = month; }

    public void addRegistration(BigDecimal v) { registration = registration.add(v); }
    public void addSubscription(BigDecimal v) { subscription = subscription.add(v); }
    public void addDelivery(BigDecimal v) { deliveryCommission = deliveryCommission.add(v); }
    public void addPerformance(BigDecimal v) { performance = performance.add(v); }
    public BigDecimal getTotal() { return registration.add(subscription).add(deliveryCommission).add(performance); }
    public String getLabel() { return month.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)); }
}
