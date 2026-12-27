package com.dairyconnect.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "daily_availability",
        uniqueConstraints = @UniqueConstraint(name = "uk_avail", columnNames = {"product_id", "available_date", "slot"}),
        indexes = @Index(name = "idx_avail_date", columnList = "available_date"))
@Getter @Setter @NoArgsConstructor
public class DailyAvailability {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Version
    private Long version;
    @ManyToOne(optional = false) @JoinColumn(name = "product_id")
    private MilkProduct product;
    @Column(name = "available_date", nullable = false)
    private LocalDate availableDate;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private TimeSlot slot;
    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal totalQuantity = BigDecimal.ZERO;
    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal reservedQuantity = BigDecimal.ZERO;

    public BigDecimal getRemaining() { return totalQuantity.subtract(reservedQuantity); }
}
