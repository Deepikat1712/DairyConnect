package com.dairyconnect.service;

import com.dairyconnect.dto.EarningsReport;
import com.dairyconnect.dto.MonthlyRow;
import com.dairyconnect.entity.*;
import com.dairyconnect.repository.BookingRepository;
import com.dairyconnect.util.Money;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.*;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class ReportService {
    private final BookingRepository bookingRepo;
    private final ReviewService reviewService;

    /** Farmer: gross = milk sales, charges = platform performance charge, net = gross minus charge. Gross is NOT profit. */
    @Transactional(readOnly = true)
    public EarningsReport farmerReport(FarmerProfile farmer) {
        return build(bookingRepo.findByFarmerOrderByCreatedAtDesc(farmer), farmer.getUser(),
                b -> Money.nz(b.getMilkAmount()), b -> Money.nz(b.getFarmerCharge()), true);
    }

    /** Delivery partner: gross = delivery charges, charges = platform commission. */
    @Transactional(readOnly = true)
    public EarningsReport partnerReport(User partner) {
        return build(bookingRepo.findByDeliveryPartnerOrderByCreatedAtDesc(partner), partner,
                b -> Money.nz(b.getDeliveryCharge()), b -> Money.nz(b.getPlatformCommission()), false);
    }

    private EarningsReport build(List<Booking> all, User owner, Function<Booking, BigDecimal> gross,
                                 Function<Booking, BigDecimal> charge, boolean byMilkType) {
        EarningsReport r = new EarningsReport();
        Map<YearMonth, MonthlyRow> months = new TreeMap<>(Comparator.reverseOrder());
        long closedNotDone = 0;
        int done = 0;
        for (Booking b : all) {
            if (b.isCompleted()) {
                done++;
                BigDecimal g = gross.apply(b), c = charge.apply(b);
                months.computeIfAbsent(YearMonth.from(b.getCompletedAt()), MonthlyRow::new).add(b.getQuantity(), g, c);
                r.setTotalLitres(r.getTotalLitres().add(b.getQuantity()));
                r.setTotalGross(r.getTotalGross().add(g));
                r.setTotalCharges(r.getTotalCharges().add(c));
                if (byMilkType) r.getGrossByMilkType().merge(b.getMilkType().getLabel(), g, BigDecimal::add);
            } else if (b.getStatus() == BookingStatus.REJECTED || b.getStatus() == BookingStatus.CANCELLED) {
                closedNotDone++;
            }
        }
        r.setMonths(new ArrayList<>(months.values()));
        r.setTotalOrders(done);
        r.setTotalNet(r.getTotalGross().subtract(r.getTotalCharges()));
        MonthlyRow current = months.get(YearMonth.now());
        if (current != null) r.setThisMonthNet(current.getNet());
        if (done > 0) r.setAveragePerOrder(r.getTotalNet().divide(BigDecimal.valueOf(done), 2, RoundingMode.HALF_UP));
        if (done + closedNotDone > 0) r.setCompletionRate(done * 100.0 / (done + closedNotDone));
        r.setAverageRating(reviewService.average(owner));
        r.setRatingCount(reviewService.count(owner));
        return r;
    }
}
