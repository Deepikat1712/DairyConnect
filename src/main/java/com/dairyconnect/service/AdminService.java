package com.dairyconnect.service;

import com.dairyconnect.dto.RevenueReport;
import com.dairyconnect.dto.RevenueRow;
import com.dairyconnect.entity.*;
import com.dairyconnect.exception.BusinessException;
import com.dairyconnect.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AdminService {
    private final UserRepository userRepo;
    private final SubscriptionPlanRepository planRepo;
    private final PaymentRepository paymentRepo;
    private final CommissionTransactionRepository commissionRepo;

    @Transactional
    public boolean toggleUser(Long userId, Long adminId) {
        User u = userRepo.findById(userId).orElseThrow(() -> new BusinessException("User not found."));
        if (u.getRole() == Role.ADMIN) throw new BusinessException("Admin accounts cannot be deactivated here.");
        if (u.getId().equals(adminId)) throw new BusinessException("You cannot deactivate yourself.");
        u.setActive(!u.isActive());
        userRepo.save(u);
        return u.isActive();
    }

    @Transactional
    public void savePlan(Long id, String name, BigDecimal price, String benefits, int reportLevel, boolean replacesCommission, boolean active) {
        if (name == null || name.isBlank() || name.length() > 60) throw new BusinessException("Plan name is required (max 60 characters).");
        if (price == null || price.signum() < 0) throw new BusinessException("Plan price cannot be negative.");
        if (reportLevel < 0 || reportLevel > 2) throw new BusinessException("Report level must be 0, 1 or 2.");
        SubscriptionPlan p;
        if (id == null) {
            if (planRepo.existsByNameIgnoreCase(name.trim())) throw new BusinessException("A plan with this name already exists.");
            p = new SubscriptionPlan();
        } else {
            p = planRepo.findById(id).orElseThrow(() -> new BusinessException("Plan not found."));
        }
        p.setName(name.trim());
        p.setMonthlyPrice(price.setScale(2, java.math.RoundingMode.HALF_UP));
        p.setBenefits(benefits == null ? null : benefits.trim());
        p.setReportLevel(reportLevel);
        p.setReplacesCommission(replacesCommission);
        p.setActive(active);
        planRepo.save(p);
        if (planRepo.findFirstByActiveTrueOrderByMonthlyPriceAscIdAsc().isEmpty())
            throw new BusinessException("At least one plan must stay active.");   // rolls back
    }

    /** Platform revenue = registration fees + subscription payments + delivery commissions + performance charges. */
    @Transactional(readOnly = true)
    public RevenueReport revenue() {
        RevenueReport rep = new RevenueReport();
        Map<YearMonth, RevenueRow> rows = new TreeMap<>(Comparator.reverseOrder());
        for (Payment p : paymentRepo.findByTypeAndStatus(PaymentType.REGISTRATION, PaymentStatus.PAID)) {
            rep.setRegistration(rep.getRegistration().add(p.getAmount()));
            rows.computeIfAbsent(YearMonth.from(p.getPaidAt()), RevenueRow::new).addRegistration(p.getAmount());
        }
        for (Payment p : paymentRepo.findByTypeAndStatus(PaymentType.SUBSCRIPTION, PaymentStatus.PAID)) {
            rep.setSubscription(rep.getSubscription().add(p.getAmount()));
            rows.computeIfAbsent(YearMonth.from(p.getPaidAt()), RevenueRow::new).addSubscription(p.getAmount());
        }
        for (CommissionTransaction c : commissionRepo.findAllByOrderByCreatedAtDesc()) {
            RevenueRow row = rows.computeIfAbsent(YearMonth.from(c.getCreatedAt()), RevenueRow::new);
            if (c.getType() == ChargeType.DELIVERY_COMMISSION) {
                rep.setDeliveryCommission(rep.getDeliveryCommission().add(c.getAmount()));
                row.addDelivery(c.getAmount());
            } else {
                rep.setPerformance(rep.getPerformance().add(c.getAmount()));
                row.addPerformance(c.getAmount());
            }
        }
        rep.setRows(new ArrayList<>(rows.values()));
        return rep;
    }
}
