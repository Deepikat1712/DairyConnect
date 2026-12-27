package com.dairyconnect.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A delivery partner's milk collection request to one farmer for one booking. */
@Entity
@Table(name = "delivery_assignments", indexes = {
        @Index(name = "idx_assign_farmer", columnList = "farmer_id"),
        @Index(name = "idx_assign_booking", columnList = "booking_id")})
@Getter @Setter @NoArgsConstructor
public class DeliveryAssignment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "booking_id")
    private Booking booking;
    @ManyToOne(optional = false) @JoinColumn(name = "partner_id")
    private User partner;
    @ManyToOne(optional = false) @JoinColumn(name = "farmer_id")
    private FarmerProfile farmer;
    @ManyToOne(optional = false) @JoinColumn(name = "product_id")
    private MilkProduct product;
    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal quantity;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 15)
    private AssignmentStatus status = AssignmentStatus.REQUESTED;
    private LocalDateTime requestedAt = LocalDateTime.now();
    private LocalDateTime respondedAt;
}
