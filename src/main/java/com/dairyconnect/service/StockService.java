package com.dairyconnect.service;

import com.dairyconnect.entity.*;
import com.dairyconnect.exception.BusinessException;
import com.dairyconnect.repository.DailyAvailabilityRepository;
import com.dairyconnect.util.Money;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Daily stock per product, date and slot. Every change takes a database row lock to prevent overselling. */
@Service
@RequiredArgsConstructor
public class StockService {
    private final DailyAvailabilityRepository repo;

    @Transactional
    public void setTotal(MilkProduct product, LocalDate date, TimeSlot slot, BigDecimal total) {
        if (total == null || total.signum() < 0) throw new BusinessException("Quantity cannot be negative.");
        if (total.compareTo(new BigDecimal("1000")) > 0) throw new BusinessException("Quantity looks too large.");
        if (date.isBefore(LocalDate.now())) throw new BusinessException("You cannot change availability for past dates.");
        DailyAvailability a = repo.lockFor(product, date, slot).orElseGet(() -> {
            DailyAvailability n = new DailyAvailability();
            n.setProduct(product);
            n.setAvailableDate(date);
            n.setSlot(slot);
            return n;
        });
        if (total.compareTo(a.getReservedQuantity()) < 0)
            throw new BusinessException("The " + slot.getLabel().toLowerCase() + " quantity cannot be lower than the "
                    + a.getReservedQuantity().stripTrailingZeros().toPlainString() + " L already reserved.");
        a.setTotalQuantity(Money.scale(total));
        repo.save(a);
    }

    @Transactional
    public void reserve(MilkProduct product, LocalDate date, TimeSlot slot, BigDecimal qty) {
        DailyAvailability a = repo.lockFor(product, date, slot)
                .orElseThrow(() -> new BusinessException("No " + product.getMilkType().getLabel().toLowerCase()
                        + " is listed for the " + slot.getLabel().toLowerCase() + " slot on " + date + "."));
        if (a.getRemaining().compareTo(qty) < 0)
            throw new BusinessException("Only " + a.getRemaining().stripTrailingZeros().toPlainString()
                    + " L is left for that slot. Please reduce the quantity.");
        a.setReservedQuantity(a.getReservedQuantity().add(qty));
        repo.save(a);
    }

    @Transactional
    public void release(MilkProduct product, LocalDate date, TimeSlot slot, BigDecimal qty) {
        repo.lockFor(product, date, slot).ifPresent(a -> {
            BigDecimal next = a.getReservedQuantity().subtract(qty);
            a.setReservedQuantity(next.signum() < 0 ? BigDecimal.ZERO : next);
            repo.save(a);
        });
    }

    @Transactional(readOnly = true)
    public BigDecimal remaining(MilkProduct product, LocalDate date, TimeSlot slot) {
        return repo.findByProductAndAvailableDateAndSlot(product, date, slot)
                .map(DailyAvailability::getRemaining).orElse(BigDecimal.ZERO);
    }
}
