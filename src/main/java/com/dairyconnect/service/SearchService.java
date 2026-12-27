package com.dairyconnect.service;

import com.dairyconnect.dto.FarmerCard;
import com.dairyconnect.entity.*;
import com.dairyconnect.repository.DailyAvailabilityRepository;
import com.dairyconnect.repository.MilkProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class SearchService {
    private final MilkProductRepository productRepo;
    private final DailyAvailabilityRepository availabilityRepo;
    private final ReviewService reviewService;

    /**
     * Location-based farmer discovery. Location text is matched against village, area, city, district and pincode.
     * slot/minQty are used by delivery partners who need a given quantity in a given slot.
     */
    @Transactional(readOnly = true)
    public List<FarmerCard> search(String location, MilkType type, BigDecimal maxPrice, boolean onlyAvailable,
                                   LocalDate date, TimeSlot slot, BigDecimal minQty) {
        Map<Long, Map<TimeSlot, BigDecimal>> stock = new HashMap<>();
        for (DailyAvailability a : availabilityRepo.findByAvailableDate(date)) {
            stock.computeIfAbsent(a.getProduct().getId(), k -> new EnumMap<>(TimeSlot.class)).put(a.getSlot(), a.getRemaining());
        }
        List<FarmerCard> out = new ArrayList<>();
        for (MilkProduct p : productRepo.findByActiveTrue()) {
            FarmerProfile f = p.getFarmer();
            User u = f.getUser();
            if (!u.isActive()) continue;
            if (type != null && p.getMilkType() != type) continue;
            if (maxPrice != null && p.getPricePerLitre().compareTo(maxPrice) > 0) continue;
            if (!matches(f, location)) continue;
            Map<TimeSlot, BigDecimal> st = stock.getOrDefault(p.getId(), Map.of());
            BigDecimal morning = st.getOrDefault(TimeSlot.MORNING, BigDecimal.ZERO);
            BigDecimal evening = st.getOrDefault(TimeSlot.EVENING, BigDecimal.ZERO);
            BigDecimal slotRemaining = slot == null ? morning.add(evening) : st.getOrDefault(slot, BigDecimal.ZERO);
            if (minQty != null && slotRemaining.compareTo(minQty) < 0) continue;
            if (onlyAvailable && slotRemaining.signum() <= 0) continue;
            out.add(card(p, f, u, morning, evening, slotRemaining));
        }
        out.sort(Comparator.comparing(FarmerCard::getPricePerLitre));
        return out;
    }

    @Transactional(readOnly = true)
    public FarmerCard cardFor(Long productId, LocalDate date) {
        MilkProduct p = productRepo.findById(productId).orElse(null);
        if (p == null || !p.isActive() || !p.getFarmer().getUser().isActive()) return null;
        BigDecimal m = BigDecimal.ZERO, e = BigDecimal.ZERO;
        for (DailyAvailability a : availabilityRepo.findByProductAndAvailableDateGreaterThanEqualOrderByAvailableDateAscSlotAsc(p, date)) {
            if (!a.getAvailableDate().equals(date)) continue;
            if (a.getSlot() == TimeSlot.MORNING) m = a.getRemaining(); else e = a.getRemaining();
        }
        return card(p, p.getFarmer(), p.getFarmer().getUser(), m, e, m.add(e));
    }

    private FarmerCard card(MilkProduct p, FarmerProfile f, User u, BigDecimal m, BigDecimal e, BigDecimal slotRem) {
        FarmerCard c = new FarmerCard();
        c.setProductId(p.getId());
        c.setFarmerId(f.getId());
        c.setFarmName(f.getFarmName() != null && !f.getFarmName().isBlank() ? f.getFarmName() : u.getFullName());
        c.setVillage(f.getVillage());
        c.setArea(f.getArea());
        c.setCity(f.getCity());
        c.setDistrict(f.getDistrict());
        c.setPincode(f.getPincode());
        c.setMilkType(p.getMilkType());
        c.setPricePerLitre(p.getPricePerLitre());
        c.setMorningRemaining(m);
        c.setEveningRemaining(e);
        c.setSlotRemaining(slotRem);
        c.setRating(reviewService.average(u));
        c.setRatingCount(reviewService.count(u));
        return c;
    }

    private boolean matches(FarmerProfile f, String location) {
        if (location == null || location.isBlank()) return true;
        String q = location.trim().toLowerCase();
        for (String s : new String[]{f.getVillage(), f.getArea(), f.getCity(), f.getDistrict(), f.getPincode()}) {
            if (s != null && s.toLowerCase().contains(q)) return true;
        }
        return false;
    }
}
