package com.dairyconnect.service;

import com.dairyconnect.dto.RegistrationForm;
import com.dairyconnect.entity.*;
import com.dairyconnect.exception.BusinessException;
import com.dairyconnect.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class RegistrationService {
    private final UserRepository userRepo;
    private final FarmerProfileRepository farmerRepo;
    private final ConsumerProfileRepository consumerRepo;
    private final DeliveryPartnerProfileRepository partnerRepo;
    private final PaymentRepository paymentRepo;
    private final PasswordEncoder encoder;
    private final PlatformSettingsService settings;
    private final NotificationService notifications;

    @Transactional
    public User register(RegistrationForm f) {
        Role role = f.getRole();
        if (role == null || role == Role.ADMIN) throw new BusinessException("Invalid registration type.");
        if (userRepo.existsByEmailIgnoreCase(f.getEmail().trim())) throw new BusinessException("An account with this email already exists.");

        User u = new User();
        u.setFullName(f.getFullName().trim());
        u.setEmail(f.getEmail().trim().toLowerCase());
        u.setPhone(f.getPhone());
        u.setPassword(encoder.encode(f.getPassword()));
        u.setRole(role);
        u.setRegistrationFeePaid(true);
        userRepo.save(u);

        switch (role) {
            case FARMER -> {
                FarmerProfile p = new FarmerProfile();
                p.setUser(u);
                p.setFarmName(f.getFarmName());
                p.setVillage(f.getVillage());
                p.setArea(f.getArea());
                p.setCity(f.getCity());
                p.setDistrict(f.getDistrict());
                p.setPincode(f.getPincode());
                p.setAddressLine(f.getAddressLine());
                farmerRepo.save(p);
            }
            case CONSUMER -> {
                ConsumerProfile p = new ConsumerProfile();
                p.setUser(u);
                p.setAddressLine(f.getAddressLine());
                p.setArea(f.getArea());
                p.setCity(f.getCity());
                p.setDistrict(f.getDistrict());
                p.setPincode(f.getPincode());
                consumerRepo.save(p);
            }
            default -> {
                DeliveryPartnerProfile p = new DeliveryPartnerProfile();
                p.setUser(u);
                p.setServiceArea(f.getServiceArea());
                p.setCity(f.getCity());
                p.setPincode(f.getPincode());
                p.setVehicleType(f.getVehicleType());
                partnerRepo.save(p);
            }
        }

        BigDecimal fee = settings.registrationFee(role);
        Payment pay = new Payment();
        pay.setUser(u);
        pay.setType(PaymentType.REGISTRATION);
        pay.setMethod(PaymentMethod.SIMULATED);
        pay.setAmount(fee);
        pay.setStatus(PaymentStatus.PAID);
        pay.setPaidAt(LocalDateTime.now());
        pay.setDescription("One-time registration fee (simulated)");
        paymentRepo.save(pay);

        notifications.notify(u, "Welcome to DairyConnect! Your registration fee has been recorded.", null);
        return u;
    }
}
