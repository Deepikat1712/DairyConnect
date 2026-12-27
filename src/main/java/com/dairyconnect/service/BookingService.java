package com.dairyconnect.service;

import com.dairyconnect.dto.FarmerCard;
import com.dairyconnect.entity.*;
import com.dairyconnect.exception.BusinessException;
import com.dairyconnect.repository.*;
import com.dairyconnect.util.Money;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * The heart of DairyConnect: both ordering workflows.
 * Every state-changing method first locks the booking row (SELECT ... FOR UPDATE), so two users
 * can never accept the same delivery or consume the same litres at the same time.
 */
@Service
@RequiredArgsConstructor
public class BookingService {
    private final BookingRepository bookingRepo;
    private final MilkProductRepository productRepo;
    private final DeliveryAssignmentRepository assignmentRepo;
    private final PaymentRepository paymentRepo;
    private final CommissionTransactionRepository commissionRepo;
    private final DeliveryPartnerProfileRepository partnerProfileRepo;
    private final StockService stockService;
    private final SearchService searchService;
    private final NotificationService notifications;
    private final PlatformSettingsService settings;
    private final ChargeService charges;

    // ------------------------------------------------------------------ helpers

    private Booking lock(Long id) {
        return bookingRepo.findByIdForUpdate(id).orElseThrow(() -> new BusinessException("Order not found."));
    }

    private void validate(BigDecimal qty, LocalDate date) {
        if (qty == null || qty.compareTo(new BigDecimal("0.5")) < 0) throw new BusinessException("The minimum order is 0.5 litre.");
        if (qty.compareTo(new BigDecimal("50")) > 0) throw new BusinessException("The maximum quantity per order is 50 litres.");
        if (date == null || date.isBefore(LocalDate.now()) || date.isAfter(LocalDate.now().plusDays(6)))
            throw new BusinessException("Choose a date between today and the next 6 days.");
    }

    private void requireFarmer(Booking b, User farmerUser) {
        if (b.getFarmer() == null || !b.getFarmer().getUser().getId().equals(farmerUser.getId()))
            throw new AccessDeniedException("This order does not belong to you.");
    }

    private void requirePartner(Booking b, User partner) {
        if (b.getDeliveryPartner() == null || !b.getDeliveryPartner().getId().equals(partner.getId()))
            throw new AccessDeniedException("This delivery is not assigned to you.");
    }

    private void createPayment(Booking b) {
        Payment p = new Payment();
        p.setUser(b.getConsumer());
        p.setBooking(b);
        p.setType(PaymentType.ORDER);
        p.setMethod(b.getPaymentMethod());
        p.setAmount(b.getTotalAmount());
        p.setDescription("Order #" + b.getId());
        paymentRepo.save(p);
    }

    private void updatePayment(Booking b, PaymentStatus status) {
        paymentRepo.findFirstByBookingAndType(b, PaymentType.ORDER).ifPresent(p -> {
            p.setAmount(b.getTotalAmount());
            p.setStatus(status);
            if (status == PaymentStatus.PAID) p.setPaidAt(LocalDateTime.now());
            paymentRepo.save(p);
        });
    }

    private void releaseStock(Booking b) {
        if (b.isStockReserved() && b.getProduct() != null) {
            stockService.release(b.getProduct(), b.getServiceDate(), b.getSlot(), b.getQuantity());
            b.setStockReserved(false);
        }
    }

    /** Marks the order completed and books the platform's share. Delivery commission only applies to DELIVERY orders. */
    private void complete(Booking b) {
        b.setCompletedAt(LocalDateTime.now());
        updatePayment(b, PaymentStatus.PAID);
        if (b.getFarmer() != null) {
            User farmerUser = b.getFarmer().getUser();
            BigDecimal charge = charges.farmerCharge(farmerUser, b.getMilkAmount());
            b.setFarmerCharge(charge);
            if (charge.signum() > 0) {
                saveCharge(b, farmerUser, ChargeType.PERFORMANCE_CHARGE, b.getMilkAmount(), settings.performancePercent(), charge);
            }
        }
        if (b.isDelivery()) {
            BigDecimal commission = charges.deliveryCommission(b.getDeliveryPartner(), b.getDeliveryCharge());
            b.setPlatformCommission(commission);
            b.setPartnerEarning(b.getDeliveryCharge().subtract(commission));
            if (commission.signum() > 0) {
                saveCharge(b, b.getDeliveryPartner(), ChargeType.DELIVERY_COMMISSION, b.getDeliveryCharge(), settings.commissionPercent(), commission);
            }
        }
    }

    private void saveCharge(Booking b, User payer, ChargeType type, BigDecimal base, BigDecimal pct, BigDecimal amount) {
        CommissionTransaction t = new CommissionTransaction();
        t.setBooking(b);
        t.setUser(payer);
        t.setType(type);
        t.setBaseAmount(base);
        t.setPercent(pct);
        t.setAmount(amount);
        commissionRepo.save(t);
    }

    // ------------------------------------------------------------------ OPTION A: direct farmer booking

    @Transactional
    public Booking placePickupBooking(User consumer, Long productId, LocalDate date, TimeSlot slot, BigDecimal qty) {
        validate(qty, date);
        if (slot == null) throw new BusinessException("Choose a time slot.");
        qty = Money.scale(qty);
        MilkProduct product = productRepo.findById(productId).orElseThrow(() -> new BusinessException("Milk listing not found."));
        if (!product.isActive() || !product.getFarmer().getUser().isActive())
            throw new BusinessException("This farmer is not accepting bookings right now.");
        if (product.getFarmer().getUser().getId().equals(consumer.getId())) throw new BusinessException("You cannot book your own milk.");

        // stock is reserved immediately (row lock) so nobody else can book the same litres; released on reject/cancel
        stockService.reserve(product, date, slot, qty);

        Booking b = new Booking();
        b.setConsumer(consumer);
        b.setFarmer(product.getFarmer());
        b.setProduct(product);
        b.setMilkType(product.getMilkType());
        b.setSlot(slot);
        b.setServiceDate(date);
        b.setQuantity(qty);
        b.setFulfillment(FulfillmentType.PICKUP);
        b.setStatus(BookingStatus.PENDING);
        b.setPricePerLitre(product.getPricePerLitre());
        b.setMilkAmount(Money.scale(product.getPricePerLitre().multiply(qty)));
        b.setDeliveryCharge(BigDecimal.ZERO);
        b.setTotalAmount(b.getMilkAmount());
        b.setPaymentMethod(PaymentMethod.CASH_ON_PICKUP);
        b.setStockReserved(true);
        bookingRepo.save(b);
        createPayment(b);
        notifications.notify(product.getFarmer().getUser(), "New booking #" + b.getId() + ": " + qty.stripTrailingZeros().toPlainString()
                + " L " + product.getMilkType().getLabel().toLowerCase() + " for " + date + " (" + slot.getLabel().toLowerCase() + ").", "/farmer/bookings");
        return b;
    }

    @Transactional
    public void farmerDecide(User farmerUser, Long bookingId, boolean accept) {
        Booking b = lock(bookingId);
        requireFarmer(b, farmerUser);
        if (!b.isPickup()) throw new BusinessException("Delivery orders are handled through collection requests.");
        if (accept) {
            b.moveTo(BookingStatus.CONFIRMED);
            notifications.notify(b.getConsumer(), "Order #" + b.getId() + " is confirmed. Collect your milk from the farm.", "/consumer/orders/" + b.getId());
        } else {
            b.moveTo(BookingStatus.REJECTED);
            releaseStock(b);
            updatePayment(b, PaymentStatus.CANCELLED);
            notifications.notify(b.getConsumer(), "Order #" + b.getId() + " was rejected by the farmer.", "/consumer/orders/" + b.getId());
        }
        bookingRepo.save(b);
    }

    @Transactional
    public void farmerMarkCollected(User farmerUser, Long bookingId) {
        Booking b = lock(bookingId);
        requireFarmer(b, farmerUser);
        if (!b.isPickup()) throw new BusinessException("Only direct pickup orders can be marked collected by the farmer.");
        b.moveTo(BookingStatus.PICKED_UP);
        complete(b);
        bookingRepo.save(b);
        notifications.notify(b.getConsumer(), "Order #" + b.getId() + " was collected. Please rate the farmer.", "/consumer/orders/" + b.getId());
    }

    // ------------------------------------------------------------------ OPTION B: delivery partner booking

    @Transactional
    public Booking placeDeliveryRequest(User consumer, MilkType type, LocalDate date, TimeSlot slot, BigDecimal qty,
                                        String address, String pincode, String preferredTime) {
        validate(qty, date);
        if (type == null || slot == null) throw new BusinessException("Choose milk type and time slot.");
        if (address == null || address.trim().length() < 10 || address.length() > 300)
            throw new BusinessException("Enter a full delivery address (10 to 300 characters).");
        if (pincode == null || !pincode.matches("^[1-9]\\d{5}$")) throw new BusinessException("Enter a valid 6-digit pincode.");
        if (preferredTime == null || preferredTime.isBlank() || preferredTime.length() > 40) throw new BusinessException("Choose a preferred delivery time.");

        Booking b = new Booking();
        b.setConsumer(consumer);
        b.setMilkType(type);
        b.setSlot(slot);
        b.setServiceDate(date);
        b.setQuantity(Money.scale(qty));
        b.setFulfillment(FulfillmentType.DELIVERY);
        b.setStatus(BookingStatus.DELIVERY_REQUESTED);
        b.setDeliveryAddress(address.trim());
        b.setDeliveryPincode(pincode);
        b.setPreferredTime(preferredTime);
        b.setDeliveryCharge(settings.deliveryCharge());
        b.setTotalAmount(b.getDeliveryCharge());   // milk price is added once a farmer confirms
        b.setPaymentMethod(PaymentMethod.CASH_ON_DELIVERY);
        bookingRepo.save(b);
        createPayment(b);

        for (DeliveryPartnerProfile p : partnerProfileRepo.findByAvailableTrue()) {
            if (p.getUser().isActive()) {
                notifications.notify(p.getUser(), "New delivery request #" + b.getId() + " in " + pincode + ".", "/delivery/available");
            }
        }
        return b;
    }

    @Transactional
    public void acceptDelivery(User partner, Long bookingId) {
        DeliveryPartnerProfile profile = partnerProfileRepo.findByUser(partner).orElseThrow(() -> new BusinessException("Profile not found."));
        if (!profile.isAvailable()) throw new BusinessException("Set your status to Available before accepting orders.");
        Booking b = lock(bookingId);   // row lock: the second partner waits here and then sees the order is taken
        if (!b.isDelivery() || b.getStatus() != BookingStatus.DELIVERY_REQUESTED || b.getDeliveryPartner() != null)
            throw new BusinessException("This request is no longer available. Another partner may have accepted it.");
        b.setDeliveryPartner(partner);
        b.moveTo(BookingStatus.DELIVERY_ASSIGNED);
        bookingRepo.save(b);
        notifications.notify(b.getConsumer(), "A delivery partner accepted order #" + b.getId() + " and will arrange your milk.", "/consumer/orders/" + b.getId());
    }

    @Transactional
    public void declineDelivery(User partner, Long bookingId) {
        Booking b = lock(bookingId);
        if (b.getStatus() != BookingStatus.DELIVERY_REQUESTED) throw new BusinessException("This request is no longer available.");
        b.getDeclinedPartnerIds().add(partner.getId());
        bookingRepo.save(b);
    }

    @Transactional(readOnly = true)
    public List<Booking> availableRequests(User partner) {
        return bookingRepo.findByStatusOrderByCreatedAtAsc(BookingStatus.DELIVERY_REQUESTED).stream()
                .filter(b -> !b.getDeclinedPartnerIds().contains(partner.getId()))
                .filter(b -> !b.getServiceDate().isBefore(LocalDate.now()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FarmerCard> candidateFarmers(User partner, Long bookingId, String location) {
        Booking b = partnerBooking(partner, bookingId);
        if (b.getStatus() != BookingStatus.DELIVERY_ASSIGNED)
            throw new BusinessException("You can choose a farmer only while the order is waiting for a farmer.");
        String loc = location == null || location.isBlank() ? null : location;
        return searchService.search(loc, b.getMilkType(), null, true, b.getServiceDate(), b.getSlot(), b.getQuantity());
    }

    @Transactional
    public void sendCollectionRequest(User partner, Long bookingId, Long productId) {
        Booking b = lock(bookingId);
        requirePartner(b, partner);
        if (b.getStatus() != BookingStatus.DELIVERY_ASSIGNED) throw new BusinessException("A collection request is already pending or finished for this order.");
        MilkProduct p = productRepo.findById(productId).orElseThrow(() -> new BusinessException("Farmer listing not found."));
        if (!p.isActive() || !p.getFarmer().getUser().isActive()) throw new BusinessException("This farmer is not available.");
        if (p.getMilkType() != b.getMilkType()) throw new BusinessException("This farmer does not sell the requested milk type.");
        BigDecimal remaining = stockService.remaining(p, b.getServiceDate(), b.getSlot());
        if (remaining.compareTo(b.getQuantity()) < 0)
            throw new BusinessException("This farmer has only " + remaining.stripTrailingZeros().toPlainString() + " L for that slot.");

        DeliveryAssignment a = new DeliveryAssignment();
        a.setBooking(b);
        a.setPartner(partner);
        a.setFarmer(p.getFarmer());
        a.setProduct(p);
        a.setQuantity(b.getQuantity());
        assignmentRepo.save(a);
        b.moveTo(BookingStatus.FARMER_CONFIRMATION_PENDING);
        bookingRepo.save(b);
        notifications.notify(p.getFarmer().getUser(), partner.getFullName() + " requests " + b.getQuantity().stripTrailingZeros().toPlainString()
                + " L of milk for " + b.getServiceDate() + " (" + b.getSlot().getLabel().toLowerCase() + ").", "/farmer/requests");
        notifications.notify(b.getConsumer(), "Your delivery partner asked a farmer to confirm milk for order #" + b.getId() + ".", "/consumer/orders/" + b.getId());
    }

    @Transactional
    public void farmerRespondToCollection(User farmerUser, Long assignmentId, boolean accept) {
        DeliveryAssignment peek = assignmentRepo.findById(assignmentId).orElseThrow(() -> new BusinessException("Request not found."));
        Booking b = lock(peek.getBooking().getId());               // always lock the booking first
        DeliveryAssignment a = assignmentRepo.findById(assignmentId).orElseThrow();
        if (!a.getFarmer().getUser().getId().equals(farmerUser.getId())) throw new AccessDeniedException("This request is not yours.");
        if (a.getStatus() != AssignmentStatus.REQUESTED) throw new BusinessException("This request has already been answered or cancelled.");
        a.setRespondedAt(LocalDateTime.now());
        if (accept) {
            stockService.reserve(a.getProduct(), b.getServiceDate(), b.getSlot(), a.getQuantity());   // throws if stock is gone
            a.setStatus(AssignmentStatus.CONFIRMED);
            b.setFarmer(a.getFarmer());
            b.setProduct(a.getProduct());
            b.setPricePerLitre(a.getProduct().getPricePerLitre());
            b.setMilkAmount(Money.scale(b.getPricePerLitre().multiply(b.getQuantity())));
            b.setTotalAmount(b.getMilkAmount().add(b.getDeliveryCharge()));
            b.setStockReserved(true);
            b.moveTo(BookingStatus.FARMER_CONFIRMED);
            updatePayment(b, PaymentStatus.PENDING);
            notifications.notify(a.getPartner(), "Farmer confirmed milk for order #" + b.getId() + ". Collect it on " + b.getServiceDate() + ".", "/delivery/orders");
            notifications.notify(b.getConsumer(), "Milk is confirmed for order #" + b.getId() + ". Total: ₹" + b.getTotalAmount() + ".", "/consumer/orders/" + b.getId());
        } else {
            a.setStatus(AssignmentStatus.REJECTED);
            b.moveTo(BookingStatus.DELIVERY_ASSIGNED);
            notifications.notify(a.getPartner(), "A farmer could not confirm milk for order #" + b.getId() + ". Please choose another farmer.", "/delivery/orders");
        }
        assignmentRepo.save(a);
        bookingRepo.save(b);
    }

    @Transactional
    public void partnerMarkCollected(User partner, Long bookingId) {
        Booking b = lock(bookingId);
        requirePartner(b, partner);
        b.moveTo(BookingStatus.PICKED_UP);
        bookingRepo.save(b);
        notifications.notify(b.getConsumer(), "Milk for order #" + b.getId() + " has been collected from the farmer.", "/consumer/orders/" + b.getId());
    }

    @Transactional
    public void partnerOutForDelivery(User partner, Long bookingId) {
        Booking b = lock(bookingId);
        requirePartner(b, partner);
        b.moveTo(BookingStatus.OUT_FOR_DELIVERY);
        bookingRepo.save(b);
        notifications.notify(b.getConsumer(), "Order #" + b.getId() + " is out for delivery.", "/consumer/orders/" + b.getId());
    }

    @Transactional
    public void partnerDelivered(User partner, Long bookingId) {
        Booking b = lock(bookingId);
        requirePartner(b, partner);
        b.moveTo(BookingStatus.DELIVERED);
        complete(b);
        bookingRepo.save(b);
        notifications.notify(b.getConsumer(), "Order #" + b.getId() + " was delivered. Please rate your farmer and delivery partner.", "/consumer/orders/" + b.getId());
        if (b.getFarmer() != null) notifications.notify(b.getFarmer().getUser(), "Order #" + b.getId() + " was delivered to the consumer.", "/farmer/bookings?view=history");
    }

    // ------------------------------------------------------------------ cancellation

    @Transactional
    public void cancelByConsumer(User consumer, Long bookingId) {
        Booking b = lock(bookingId);
        if (!b.getConsumer().getId().equals(consumer.getId())) throw new AccessDeniedException("This order is not yours.");
        cancel(b);
    }

    @Transactional
    public void cancelByAdmin(Long bookingId) {
        cancel(lock(bookingId));
    }

    private void cancel(Booking b) {
        if (!b.isCancellable()) throw new BusinessException("This order can no longer be cancelled.");
        b.moveTo(BookingStatus.CANCELLED);
        releaseStock(b);
        for (DeliveryAssignment a : assignmentRepo.findByBookingAndStatus(b, AssignmentStatus.REQUESTED)) {
            a.setStatus(AssignmentStatus.CANCELLED);
            assignmentRepo.save(a);
        }
        updatePayment(b, PaymentStatus.CANCELLED);
        bookingRepo.save(b);
        if (b.getFarmer() != null) notifications.notify(b.getFarmer().getUser(), "Order #" + b.getId() + " was cancelled.", "/farmer/bookings?view=history");
        if (b.getDeliveryPartner() != null) notifications.notify(b.getDeliveryPartner(), "Order #" + b.getId() + " was cancelled.", "/delivery/orders");
        notifications.notify(b.getConsumer(), "Order #" + b.getId() + " was cancelled.", "/consumer/orders/" + b.getId());
    }

    // ------------------------------------------------------------------ safe reads

    @Transactional(readOnly = true)
    public Booking consumerBooking(User consumer, Long id) {
        Booking b = bookingRepo.findById(id).orElseThrow(() -> new BusinessException("Order not found."));
        if (!b.getConsumer().getId().equals(consumer.getId())) throw new AccessDeniedException("This order is not yours.");
        return b;
    }

    @Transactional(readOnly = true)
    public Booking partnerBooking(User partner, Long id) {
        Booking b = bookingRepo.findById(id).orElseThrow(() -> new BusinessException("Order not found."));
        requirePartner(b, partner);
        return b;
    }
}
