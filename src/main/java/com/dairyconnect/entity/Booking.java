package com.dairyconnect.entity;

import com.dairyconnect.exception.BusinessException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "bookings", indexes = {
        @Index(name = "idx_booking_status", columnList = "status"),
        @Index(name = "idx_booking_consumer", columnList = "consumer_id"),
        @Index(name = "idx_booking_farmer", columnList = "farmer_id"),
        @Index(name = "idx_booking_partner", columnList = "delivery_partner_id")})
@Getter @Setter @NoArgsConstructor
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Version
    private Long version;

    @ManyToOne(optional = false) @JoinColumn(name = "consumer_id")
    private User consumer;
    @ManyToOne @JoinColumn(name = "farmer_id")
    private FarmerProfile farmer;
    @ManyToOne @JoinColumn(name = "product_id")
    private MilkProduct product;
    @ManyToOne @JoinColumn(name = "delivery_partner_id")
    private User deliveryPartner;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private MilkType milkType;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private TimeSlot slot;
    @Column(nullable = false)
    private LocalDate serviceDate;
    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal quantity;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private FulfillmentType fulfillment;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40)
    private BookingStatus status;

    @Column(length = 300) private String deliveryAddress;
    @Column(length = 6) private String deliveryPincode;
    @Column(length = 40) private String preferredTime;

    @Column(precision = 8, scale = 2) private BigDecimal pricePerLitre;
    @Column(precision = 10, scale = 2) private BigDecimal milkAmount = BigDecimal.ZERO;
    @Column(precision = 10, scale = 2) private BigDecimal deliveryCharge = BigDecimal.ZERO;
    @Column(precision = 10, scale = 2) private BigDecimal platformCommission = BigDecimal.ZERO;
    @Column(precision = 10, scale = 2) private BigDecimal partnerEarning = BigDecimal.ZERO;
    @Column(precision = 10, scale = 2) private BigDecimal farmerCharge = BigDecimal.ZERO;
    @Column(precision = 10, scale = 2) private BigDecimal totalAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING) @Column(length = 20)
    private PaymentMethod paymentMethod;
    private boolean stockReserved;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();

    @ElementCollection
    @CollectionTable(name = "booking_declined_partners", joinColumns = @JoinColumn(name = "booking_id"))
    @Column(name = "partner_id")
    private Set<Long> declinedPartnerIds = new HashSet<>();

    @PreUpdate
    void touch() { updatedAt = LocalDateTime.now(); }

    /** Enforces the legal status transitions. */
    public void moveTo(BookingStatus next) {
        if (!status.canMoveTo(next)) {
            throw new BusinessException("This order cannot change from " + status.getLabel() + " to " + next.getLabel() + ".");
        }
        status = next;
    }

    public boolean isPickup() { return fulfillment == FulfillmentType.PICKUP; }
    public boolean isDelivery() { return fulfillment == FulfillmentType.DELIVERY; }
    public boolean isCancellable() { return status.canMoveTo(BookingStatus.CANCELLED); }
    public boolean isCompleted() { return completedAt != null; }
    public boolean isClosed() {
        return completedAt != null || status == BookingStatus.REJECTED || status == BookingStatus.CANCELLED;
    }

    public String getStatusLabel() {
        if (isPickup()) {
            if (status == BookingStatus.CONFIRMED) return "Ready for pickup";
            if (status == BookingStatus.PICKED_UP) return "Collected";
        }
        return status.getLabel();
    }

    public boolean isPickupDetailsVisibleToConsumer() {
        return isPickup() && (status == BookingStatus.CONFIRMED || status == BookingStatus.PICKED_UP);
    }

    public boolean isPickupDetailsVisibleToPartner() {
        return isDelivery() && farmer != null && (status == BookingStatus.FARMER_CONFIRMED
                || status == BookingStatus.PICKED_UP || status == BookingStatus.OUT_FOR_DELIVERY);
    }

    public List<String> getTrackingSteps() {
        return isPickup() ? List.of("Booked", "Farmer confirmed", "Collected")
                : List.of("Requested", "Partner accepted", "Farmer confirmed", "Milk collected", "Out for delivery", "Delivered");
    }

    /** Index of the last finished step, or -1 when the order was rejected or cancelled. */
    public int getTrackingIndex() {
        if (status == BookingStatus.REJECTED || status == BookingStatus.CANCELLED) return -1;
        if (isPickup()) {
            return switch (status) {
                case PENDING -> 0;
                case CONFIRMED -> 1;
                default -> 2;
            };
        }
        return switch (status) {
            case DELIVERY_REQUESTED -> 0;
            case DELIVERY_ASSIGNED, FARMER_CONFIRMATION_PENDING -> 1;
            case FARMER_CONFIRMED -> 2;
            case PICKED_UP -> 3;
            case OUT_FOR_DELIVERY -> 4;
            default -> 5;
        };
    }
}
