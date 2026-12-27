package com.dairyconnect.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments", indexes = @Index(name = "idx_payment_user", columnList = "user_id"))
@Getter @Setter @NoArgsConstructor
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "user_id")
    private User user;
    @ManyToOne @JoinColumn(name = "booking_id")
    private Booking booking;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 15)
    private PaymentType type;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private PaymentMethod method;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 15)
    private PaymentStatus status = PaymentStatus.PENDING;
    @Column(length = 200) private String description;
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime paidAt;
}
