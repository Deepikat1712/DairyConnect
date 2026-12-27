package com.dairyconnect.dto;

import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.*;

@Getter @Setter
public class EarningsReport {
    private List<MonthlyRow> months = new ArrayList<>();
    private int totalOrders;
    private BigDecimal totalLitres = BigDecimal.ZERO;
    private BigDecimal totalGross = BigDecimal.ZERO;
    private BigDecimal totalCharges = BigDecimal.ZERO;
    private BigDecimal totalNet = BigDecimal.ZERO;
    private BigDecimal thisMonthNet = BigDecimal.ZERO;
    private BigDecimal averagePerOrder = BigDecimal.ZERO;
    private Map<String, BigDecimal> grossByMilkType = new LinkedHashMap<>();
    private double completionRate = 100;
    private double averageRating;
    private long ratingCount;
}
