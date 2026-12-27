package com.dairyconnect;

import com.dairyconnect.entity.BookingStatus;
import com.dairyconnect.util.Money;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class MoneyAndStatusTest {

    @Test
    void deliveryCommissionExample() {
        assertEquals(new BigDecimal("1.00"), Money.percentOf(new BigDecimal("20"), new BigDecimal("5")));
    }

    @Test
    void performanceChargeExamples() {
        BigDecimal three = new BigDecimal("3");
        assertEquals(new BigDecimal("60.00"), Money.percentOf(new BigDecimal("2000"), three));
        assertEquals(new BigDecimal("150.00"), Money.percentOf(new BigDecimal("5000"), three));
        assertEquals(new BigDecimal("300.00"), Money.percentOf(new BigDecimal("10000"), three));
    }

    @Test
    void validAndInvalidTransitions() {
        assertTrue(BookingStatus.PENDING.canMoveTo(BookingStatus.CONFIRMED));
        assertTrue(BookingStatus.DELIVERY_REQUESTED.canMoveTo(BookingStatus.DELIVERY_ASSIGNED));
        assertTrue(BookingStatus.FARMER_CONFIRMATION_PENDING.canMoveTo(BookingStatus.FARMER_CONFIRMED));
        assertFalse(BookingStatus.DELIVERY_REQUESTED.canMoveTo(BookingStatus.DELIVERED));
        assertFalse(BookingStatus.DELIVERED.canMoveTo(BookingStatus.CANCELLED));
        assertFalse(BookingStatus.PICKED_UP.canMoveTo(BookingStatus.CANCELLED));
        assertFalse(BookingStatus.CANCELLED.canMoveTo(BookingStatus.CONFIRMED));
    }
}
