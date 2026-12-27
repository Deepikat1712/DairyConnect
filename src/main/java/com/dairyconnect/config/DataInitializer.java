package com.dairyconnect.config;

import com.dairyconnect.dto.RegistrationForm;
import com.dairyconnect.entity.*;
import com.dairyconnect.repository.*;
import com.dairyconnect.service.PlatformSettingsService;
import com.dairyconnect.service.RegistrationService;
import com.dairyconnect.service.StockService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Seeds platform settings, subscription plans, the admin account and (optionally) demo data. */
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {
    private final PlatformSettingsService settings;
    private final SubscriptionPlanRepository planRepo;
    private final UserRepository userRepo;
    private final FarmerProfileRepository farmerRepo;
    private final MilkProductRepository productRepo;
    private final PasswordEncoder encoder;
    private final RegistrationService registration;
    private final StockService stock;

    @Value("${dairyconnect.admin.name}") private String adminName;
    @Value("${dairyconnect.admin.email}") private String adminEmail;
    @Value("${dairyconnect.admin.password}") private String adminPassword;
    @Value("${dairyconnect.sample-data.enabled:false}") private boolean sampleData;

    @Override
    @Transactional
    public void run(String... args) {
        settings.ensureDefaults();
        seedPlans();
        seedAdmin();
        if (sampleData && userRepo.countByRole(Role.FARMER) == 0) seedDemo();
    }

    private void seedPlans() {
        if (planRepo.count() > 0) return;
        plan("Basic", "0", "Free monthly usage\nBasic dashboard\nBasic order management", 0, false);
        plan("Growth", "49", "Everything in Basic\nAdditional order reports\nMonthly sales summary", 1, false);
        plan("Professional", "99", "Everything in Growth\nAdvanced business reports\nPerformance summary\nReplaces per-order commission and performance charges", 2, true);
    }

    private void plan(String name, String price, String benefits, int level, boolean replaces) {
        SubscriptionPlan p = new SubscriptionPlan();
        p.setName(name);
        p.setMonthlyPrice(new BigDecimal(price));
        p.setBenefits(benefits);
        p.setReportLevel(level);
        p.setReplacesCommission(replaces);
        planRepo.save(p);
    }

    private void seedAdmin() {
        if (userRepo.existsByEmailIgnoreCase(adminEmail)) return;
        User admin = new User();
        admin.setFullName(adminName);
        admin.setEmail(adminEmail.toLowerCase());
        admin.setPassword(encoder.encode(adminPassword));
        admin.setRole(Role.ADMIN);
        admin.setRegistrationFeePaid(true);
        userRepo.save(admin);
    }

    // ---------------- demo data (password for every demo account: Demo@1234) ----------------

    private void seedDemo() {
        farmer("kumar@dairyconnect.demo", "Kumar", "9840011111", "Kumar Dairy Farm", "Mangadu", "Poonamallee", "Chennai", "Tiruvallur", "600122",
                "12, Lake Road, Mangadu", 13.0310, 80.1180, "50", "8", "7", "68", "5", "4");
        farmer("selvi@dairyconnect.demo", "Selvi", "9840022222", "Selvi Farms", "Karapakkam", "OMR", "Chennai", "Chengalpattu", "600097",
                "45, Temple Street, Karapakkam", 12.9060, 80.2300, "48", "10", "6", "65", "6", "4");
        farmer("murugan@dairyconnect.demo", "Murugan", "9840033333", "Murugan Dairy", "Thiruverkadu", "Poonamallee", "Chennai", "Tiruvallur", "600077",
                "7, Main Road, Thiruverkadu", 13.0480, 80.1250, "52", "4", "3", "72", "7", "5");

        consumer("anitha@dairyconnect.demo", "Anitha", "9840044444", "Plot 21, Anna Nagar West", "Anna Nagar", "Chennai", "Chennai", "600040");
        consumer("ravi@dairyconnect.demo", "Ravi", "9840055555", "8/3, Gandhi Street, Velachery", "Velachery", "Chennai", "Chennai", "600042");
        partner("arun@dairyconnect.demo", "Arun", "9840066666", "Anna Nagar, Poonamallee", "Chennai", "600040", "Bike");
        partner("meena@dairyconnect.demo", "Meena", "9840077777", "Velachery, OMR", "Chennai", "600042", "Scooter");
    }

    private void farmer(String email, String name, String phone, String farm, String village, String area, String city, String district,
                        String pin, String address, double lat, double lng, String cowPrice, String cowM, String cowE,
                        String bufPrice, String bufM, String bufE) {
        RegistrationForm f = base(Role.FARMER, email, name, phone);
        f.setFarmName(farm); f.setVillage(village); f.setArea(area); f.setCity(city); f.setDistrict(district);
        f.setPincode(pin); f.setAddressLine(address);
        User u = registration.register(f);
        FarmerProfile p = farmerRepo.findByUser(u).orElseThrow();
        p.setLatitude(lat);
        p.setLongitude(lng);
        p.setDescription("Fresh milk from healthy, grass-fed cattle. Milked twice a day.");
        farmerRepo.save(p);
        product(p, MilkType.COW, cowPrice, cowM, cowE);
        product(p, MilkType.BUFFALO, bufPrice, bufM, bufE);
    }

    private void product(FarmerProfile farmer, MilkType type, String price, String morning, String evening) {
        MilkProduct mp = new MilkProduct();
        mp.setFarmer(farmer);
        mp.setMilkType(type);
        mp.setPricePerLitre(new BigDecimal(price));
        productRepo.save(mp);
        for (int i = 0; i <= 2; i++) {
            LocalDate d = LocalDate.now().plusDays(i);
            stock.setTotal(mp, d, TimeSlot.MORNING, new BigDecimal(morning));
            stock.setTotal(mp, d, TimeSlot.EVENING, new BigDecimal(evening));
        }
    }

    private void consumer(String email, String name, String phone, String address, String area, String city, String district, String pin) {
        RegistrationForm f = base(Role.CONSUMER, email, name, phone);
        f.setAddressLine(address); f.setArea(area); f.setCity(city); f.setDistrict(district); f.setPincode(pin);
        registration.register(f);
    }

    private void partner(String email, String name, String phone, String area, String city, String pin, String vehicle) {
        RegistrationForm f = base(Role.DELIVERY_PARTNER, email, name, phone);
        f.setServiceArea(area); f.setCity(city); f.setPincode(pin); f.setVehicleType(vehicle);
        registration.register(f);
    }

    private RegistrationForm base(Role role, String email, String name, String phone) {
        RegistrationForm f = new RegistrationForm();
        f.setRole(role);
        f.setEmail(email);
        f.setFullName(name);
        f.setPhone(phone);
        f.setPassword("Demo@1234");
        f.setConfirmPassword("Demo@1234");
        f.setFeeAccepted(true);
        return f;
    }
}
