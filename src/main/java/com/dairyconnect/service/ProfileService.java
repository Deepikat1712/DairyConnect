package com.dairyconnect.service;

import com.dairyconnect.dto.ProfileForm;
import com.dairyconnect.entity.*;
import com.dairyconnect.exception.BusinessException;
import com.dairyconnect.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Profiles for all three roles, plus a farmer's milk products and daily availability. */
@Service
@RequiredArgsConstructor
public class ProfileService {
    private final UserRepository userRepo;
    private final FarmerProfileRepository farmerRepo;
    private final ConsumerProfileRepository consumerRepo;
    private final DeliveryPartnerProfileRepository partnerRepo;
    private final MilkProductRepository productRepo;
    private final DailyAvailabilityRepository availabilityRepo;
    private final StockService stockService;

    @Transactional(readOnly = true)
    public FarmerProfile farmer(User u) { return farmerRepo.findByUser(u).orElseThrow(() -> new BusinessException("Farmer profile not found.")); }
    @Transactional(readOnly = true)
    public ConsumerProfile consumer(User u) { return consumerRepo.findByUser(u).orElseThrow(() -> new BusinessException("Consumer profile not found.")); }
    @Transactional(readOnly = true)
    public DeliveryPartnerProfile partner(User u) { return partnerRepo.findByUser(u).orElseThrow(() -> new BusinessException("Delivery partner profile not found.")); }

    private void updateUser(User detached, ProfileForm f) {
        User u = userRepo.findById(detached.getId()).orElseThrow();
        u.setFullName(f.getFullName().trim());
        u.setPhone(f.getPhone());
        userRepo.save(u);
    }

    private String t(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    @Transactional
    public void updateFarmer(User user, ProfileForm f) {
        updateUser(user, f);
        FarmerProfile p = farmer(user);
        if (t(f.getVillage()) == null || t(f.getCity()) == null || t(f.getPincode()) == null)
            throw new BusinessException("Village, city and pincode are required for farmers.");
        if ((f.getLatitude() == null) != (f.getLongitude() == null))
            throw new BusinessException("Enter both latitude and longitude, or leave both empty.");
        if (f.getLatitude() != null && (f.getLatitude() < -90 || f.getLatitude() > 90 || f.getLongitude() < -180 || f.getLongitude() > 180))
            throw new BusinessException("Latitude must be between -90 and 90, and longitude between -180 and 180.");
        p.setFarmName(t(f.getFarmName()));
        p.setVillage(t(f.getVillage()));
        p.setArea(t(f.getArea()));
        p.setCity(t(f.getCity()));
        p.setDistrict(t(f.getDistrict()));
        p.setPincode(t(f.getPincode()));
        p.setAddressLine(t(f.getAddressLine()));
        p.setLatitude(f.getLatitude());
        p.setLongitude(f.getLongitude());
        p.setDescription(t(f.getDescription()));
        farmerRepo.save(p);
    }

    @Transactional
    public void updateConsumer(User user, ProfileForm f) {
        updateUser(user, f);
        ConsumerProfile p = consumer(user);
        p.setAddressLine(t(f.getAddressLine()));
        p.setArea(t(f.getArea()));
        p.setCity(t(f.getCity()));
        p.setDistrict(t(f.getDistrict()));
        p.setPincode(t(f.getPincode()));
        consumerRepo.save(p);
    }

    @Transactional
    public void updatePartner(User user, ProfileForm f) {
        updateUser(user, f);
        DeliveryPartnerProfile p = partner(user);
        p.setServiceArea(t(f.getServiceArea()));
        p.setCity(t(f.getCity()));
        p.setPincode(t(f.getPincode()));
        p.setVehicleType(t(f.getVehicleType()));
        partnerRepo.save(p);
    }

    @Transactional
    public boolean toggleAvailability(User user) {
        DeliveryPartnerProfile p = partner(user);
        p.setAvailable(!p.isAvailable());
        partnerRepo.save(p);
        return p.isAvailable();
    }

    // ---- farmer products and availability ----

    @Transactional(readOnly = true)
    public List<MilkProduct> products(FarmerProfile farmer) { return productRepo.findByFarmer(farmer); }

    @Transactional
    public void saveProduct(User user, MilkType type, BigDecimal price, boolean active) {
        FarmerProfile farmer = farmer(user);
        if (price == null || price.compareTo(new BigDecimal("1")) < 0 || price.compareTo(new BigDecimal("500")) > 0)
            throw new BusinessException("Price per litre must be between ₹1 and ₹500.");
        MilkProduct p = productRepo.findByFarmerAndMilkType(farmer, type).orElseGet(() -> {
            MilkProduct n = new MilkProduct();
            n.setFarmer(farmer);
            n.setMilkType(type);
            return n;
        });
        p.setPricePerLitre(price.setScale(2, java.math.RoundingMode.HALF_UP));
        p.setActive(active);
        productRepo.save(p);
    }

    @Transactional
    public void setAvailability(User user, MilkType type, LocalDate date, BigDecimal morning, BigDecimal evening) {
        FarmerProfile farmer = farmer(user);
        MilkProduct product = productRepo.findByFarmerAndMilkType(farmer, type)
                .orElseThrow(() -> new BusinessException("Set a price for " + type.getLabel().toLowerCase() + " first."));
        if (date == null || date.isAfter(LocalDate.now().plusDays(14))) throw new BusinessException("Choose a date within the next 14 days.");
        stockService.setTotal(product, date, TimeSlot.MORNING, morning == null ? BigDecimal.ZERO : morning);
        stockService.setTotal(product, date, TimeSlot.EVENING, evening == null ? BigDecimal.ZERO : evening);
    }

    @Transactional(readOnly = true)
    public List<DailyAvailability> upcoming(FarmerProfile farmer) {
        List<DailyAvailability> out = new ArrayList<>();
        for (MilkProduct p : productRepo.findByFarmer(farmer))
            out.addAll(availabilityRepo.findByProductAndAvailableDateGreaterThanEqualOrderByAvailableDateAscSlotAsc(p, LocalDate.now()));
        out.sort(java.util.Comparator.comparing(DailyAvailability::getAvailableDate)
                .thenComparing(a -> a.getProduct().getMilkType()).thenComparing(DailyAvailability::getSlot));
        return out;
    }
}
