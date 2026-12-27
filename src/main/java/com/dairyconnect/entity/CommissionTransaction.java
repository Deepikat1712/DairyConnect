package com.dairyconnect.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "commission_transactions", indexes = @Index(name = "idx_comm_user", columnList = "user_id"))
@Getter @Setter @NoArgsConstructor
public class CommissionTransaction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "booking_id")
    private Booking booking;
    /** The farmer or delivery partner who is charged. */
    @ManyToOne(optional = false) @JoinColumn(name = "user_id")
    private User user;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 25)
    private ChargeType type;
    @Column(precision = 10, scale = 2) private BigDecimal baseAmount;
    @Column(precision = 6, scale = 2) private BigDecimal percent;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal amount;
    private LocalDateTime createdAt = LocalDateTime.now();
}
