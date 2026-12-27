package com.dairyconnect.dto;

import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter @Setter
public class RevenueReport {
    private BigDecimal registration = BigDecimal.ZERO;
    private BigDecimal subscription = BigDecimal.ZERO;
    private BigDecimal deliveryCommission = BigDecimal.ZERO;
    private BigDecimal performance = BigDecimal.ZERO;
    private List<RevenueRow> rows = new ArrayList<>();

    public BigDecimal getTotal() { return registration.add(subscription).add(deliveryCommission).add(performance); }
}
