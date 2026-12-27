package com.dairyconnect.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;

@Entity
@Table(name = "subscription_plans", uniqueConstraints = @UniqueConstraint(name = "uk_plan_name", columnNames = "name"))
@Getter @Setter @NoArgsConstructor
public class SubscriptionPlan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 60)
    private String name;
    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal monthlyPrice = BigDecimal.ZERO;
    @Column(length = 800)
    private String benefits;
    /** 0 = basic dashboard, 1 = monthly sales summary, 2 = advanced performance summary. */
    private int reportLevel;
    /** When true the monthly fee replaces per-order commission / performance charges. */
    private boolean replacesCommission;
    private boolean active = true;

    public String[] getBenefitLines() { return benefits == null ? new String[0] : benefits.split("\\r?\\n"); }
}
