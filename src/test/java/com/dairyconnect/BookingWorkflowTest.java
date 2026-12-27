package com.dairyconnect;

import com.dairyconnect.dto.RegistrationForm;
import com.dairyconnect.entity.*;
import com.dairyconnect.exception.BusinessException;
import com.dairyconnect.repository.*;
import com.dairyconnect.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class BookingWorkflowTest {
    @Autowired RegistrationService registration;
    @Autowired ProfileService profiles;
    @Autowired BookingService bookings;
    @Autowired StockService stock;
    @Autowired ReviewService reviews;
    @Autowired BookingRepository bookingRepo;
    @Autowired CommissionTransactionRepository commissionRepo;

    private final LocalDate today = LocalDate.now();

    private User user(Role role) {
        RegistrationForm f = new RegistrationForm();
        f.setRole(role);
        f.setFullName(role.name() + " Test");
        f.setEmail(UUID.randomUUID() + "@test.local");
        f.setPhone("9876543210");
        f.setPassword("Password@1");
        f.setConfirmPassword("Password@1");
        f.setFeeAccepted(true);
        f.setVillage("Testpuram"); f.setArea("Area"); f.setCity("Chennai"); f.setDistrict("Chennai"); f.setPincode("600001");
        f.setAddressLine("1 Test Street, Chennai"); f.setServiceArea("Chennai");
        return registration.register(f);
    }

    /** farmer with cow milk at Rs 50/L, 8 L morning and 7 L evening today */
    private User farmerWithMilk() {
        User farmer = user(Role.FARMER);
        profiles.saveProduct(farmer, MilkType.COW, new BigDecimal("50"), true);
        profiles.setAvailability(farmer, MilkType.COW, today, new BigDecimal("8"), new BigDecimal("7"));
        return farmer;
    }

    private MilkProduct productOf(User farmer) {
        return profiles.products(profiles.farmer(farmer)).get(0);
    }

    @Test
    void pickupFlowReservesStockCompletesAndHasNoDeliveryCommission() {
        User farmer = farmerWithMilk();
        User consumer = user(Role.CONSUMER);
        MilkProduct p = productOf(farmer);

        Booking b = bookings.placePickupBooking(consumer, p.getId(), today, TimeSlot.MORNING, new BigDecimal("3"));
        assertEquals(BookingStatus.PENDING, b.getStatus());
        assertEquals(new BigDecimal("150.00"), b.getTotalAmount());
        assertEquals(0, new BigDecimal("5").compareTo(stock.remaining(p, today, TimeSlot.MORNING)));

        bookings.farmerDecide(farmer, b.getId(), true);
        bookings.farmerMarkCollected(farmer, b.getId());

        Booking done = bookingRepo.findById(b.getId()).orElseThrow();
        assertTrue(done.isCompleted());
        assertEquals(0, BigDecimal.ZERO.compareTo(done.getPlatformCommission()), "pickup has no delivery commission");
        assertEquals(0, new BigDecimal("4.50").compareTo(done.getFarmerCharge()), "3% of Rs 150");
    }

    @Test
    void cannotBookMoreThanAvailableAndCancelRestoresStock() {
        User farmer = farmerWithMilk();
        User c1 = user(Role.CONSUMER), c2 = user(Role.CONSUMER);
        MilkProduct p = productOf(farmer);

        Booking first = bookings.placePickupBooking(c1, p.getId(), today, TimeSlot.MORNING, new BigDecimal("6"));
        assertThrows(BusinessException.class,
                () -> bookings.placePickupBooking(c2, p.getId(), today, TimeSlot.MORNING, new BigDecimal("3")));

        bookings.cancelByConsumer(c1, first.getId());
        assertEquals(0, new BigDecimal("8").compareTo(stock.remaining(p, today, TimeSlot.MORNING)));
        assertDoesNotThrow(() -> bookings.placePickupBooking(c2, p.getId(), today, TimeSlot.MORNING, new BigDecimal("3")));
    }

    @Test
    void rejectedBookingReturnsStock() {
        User farmer = farmerWithMilk();
        User c = user(Role.CONSUMER);
        MilkProduct p = productOf(farmer);
        Booking b = bookings.placePickupBooking(c, p.getId(), today, TimeSlot.EVENING, new BigDecimal("2"));
        bookings.farmerDecide(farmer, b.getId(), false);
        assertEquals(0, new BigDecimal("7").compareTo(stock.remaining(p, today, TimeSlot.EVENING)));
        assertThrows(BusinessException.class, () -> bookings.farmerDecide(farmer, b.getId(), true));
    }

    @Test
    void fullDeliveryWorkflowSplitsDeliveryChargeAndAllowsReviews() {
        User farmer = farmerWithMilk();
        User consumer = user(Role.CONSUMER);
        User partner = user(Role.DELIVERY_PARTNER);
        MilkProduct p = productOf(farmer);

        Booking b = bookings.placeDeliveryRequest(consumer, MilkType.COW, today, TimeSlot.MORNING, new BigDecimal("2"),
                "12 Gandhi Street, Chennai", "600001", "8:00 AM - 10:00 AM");
        assertEquals(BookingStatus.DELIVERY_REQUESTED, b.getStatus());
        assertThrows(BusinessException.class, () -> reviews.submit(consumer, b.getId(), ReviewTarget.FARMER, 5, "early"));

        bookings.acceptDelivery(partner, b.getId());
        bookings.sendCollectionRequest(partner, b.getId(), p.getId());
        assertEquals(0, new BigDecimal("8").compareTo(stock.remaining(p, today, TimeSlot.MORNING)), "not reserved until farmer confirms");

        Long assignmentId = findAssignmentId(b.getId());
        bookings.farmerRespondToCollection(farmer, assignmentId, true);
        assertEquals(0, new BigDecimal("6").compareTo(stock.remaining(p, today, TimeSlot.MORNING)));

        assertThrows(BusinessException.class, () -> bookings.partnerDelivered(partner, b.getId()), "cannot skip steps");
        bookings.partnerMarkCollected(partner, b.getId());
        bookings.partnerOutForDelivery(partner, b.getId());
        bookings.partnerDelivered(partner, b.getId());

        Booking done = bookingRepo.findById(b.getId()).orElseThrow();
        assertEquals(BookingStatus.DELIVERED, done.getStatus());
        assertEquals(0, new BigDecimal("100.00").compareTo(done.getMilkAmount()));
        assertEquals(0, new BigDecimal("120.00").compareTo(done.getTotalAmount()), "milk + Rs 20 delivery");
        assertEquals(0, new BigDecimal("1.00").compareTo(done.getPlatformCommission()));
        assertEquals(0, new BigDecimal("19.00").compareTo(done.getPartnerEarning()));

        reviews.submit(consumer, b.getId(), ReviewTarget.FARMER, 5, "Fresh milk");
        reviews.submit(consumer, b.getId(), ReviewTarget.DELIVERY_PARTNER, 4, null);
        assertThrows(BusinessException.class, () -> reviews.submit(consumer, b.getId(), ReviewTarget.FARMER, 5, "again"));
        assertEquals(5.0, reviews.average(farmer), 0.001);
    }

    @Autowired DeliveryAssignmentRepository assignmentRepo;

    private Long findAssignmentId(Long bookingId) {
        Booking b = bookingRepo.findById(bookingId).orElseThrow();
        return assignmentRepo.findByBookingOrderByRequestedAtDesc(b).get(0).getId();
    }

    @Test
    void onlyOnePartnerCanAcceptTheSameDeliveryRequest() throws Exception {
        User consumer = user(Role.CONSUMER);
        User partnerA = user(Role.DELIVERY_PARTNER), partnerB = user(Role.DELIVERY_PARTNER);
        Booking b = bookings.placeDeliveryRequest(consumer, MilkType.BUFFALO, today, TimeSlot.EVENING, new BigDecimal("1"),
                "5 Park Road, Chennai", "600001", "5:00 PM - 7:00 PM");

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger(), rejected = new AtomicInteger();
        for (User partner : new User[]{partnerA, partnerB}) {
            pool.submit(() -> {
                try {
                    start.await();
                    bookings.acceptDelivery(partner, b.getId());
                    ok.incrementAndGet();
                } catch (BusinessException | org.springframework.orm.ObjectOptimisticLockingFailureException e) {
                    rejected.incrementAndGet();
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
        }
        start.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS));
        assertEquals(1, ok.get(), "exactly one partner wins");
        assertEquals(1, rejected.get());
    }

    @Test
    void consumerCannotCancelAfterMilkIsPickedUp() {
        User farmer = farmerWithMilk();
        User consumer = user(Role.CONSUMER);
        User partner = user(Role.DELIVERY_PARTNER);
        MilkProduct p = productOf(farmer);
        Booking b = bookings.placeDeliveryRequest(consumer, MilkType.COW, today, TimeSlot.EVENING, new BigDecimal("1"),
                "9 Lake View, Chennai", "600001", "7:00 PM - 9:00 PM");
        bookings.acceptDelivery(partner, b.getId());
        bookings.sendCollectionRequest(partner, b.getId(), p.getId());
        bookings.farmerRespondToCollection(farmer, findAssignmentId(b.getId()), true);
        bookings.partnerMarkCollected(partner, b.getId());
        assertThrows(BusinessException.class, () -> bookings.cancelByConsumer(consumer, b.getId()));
    }
}
