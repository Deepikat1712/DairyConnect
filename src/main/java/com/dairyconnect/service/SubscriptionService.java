package com.dairyconnect.service;

import com.dairyconnect.entity.*;
import com.dairyconnect.exception.BusinessException;
import com.dairyconnect.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SubscriptionService {
    private final SubscriptionPlanRepository planRepo;
    private final UserSubscriptionRepository subRepo;
    private final PaymentRepository paymentRepo;
    private final NotificationService notifications;

    /** Active paid plan, or the cheapest (Basic) plan when the user has no active subscription. */
    @Transactional(readOnly = true)
    public SubscriptionPlan currentPlan(User user) {
        return subRepo.findFirstByUserAndActiveTrueAndEndDateGreaterThanEqualOrderByEndDateDesc(user, LocalDate.now())
                .map(UserSubscription::getPlan)
                .orElseGet(() -> planRepo.findFirstByActiveTrueOrderByMonthlyPriceAscIdAsc()
                        .orElseThrow(() -> new BusinessException("No subscription plans are configured.")));
    }

    @Transactional(readOnly = true)
    public UserSubscription currentSubscription(User user) {
        return subRepo.findFirstByUserAndActiveTrueAndEndDateGreaterThanEqualOrderByEndDateDesc(user, LocalDate.now()).orElse(null);
    }

    /** True when the user's plan replaces per-order commission (no double charging). */
    @Transactional(readOnly = true)
    public boolean waivesCommission(User user) {
        return currentPlan(user).isReplacesCommission();
    }

    @Transactional(readOnly = true)
    public List<SubscriptionPlan> activePlans() { return planRepo.findByActiveTrueOrderByMonthlyPriceAsc(); }

    @Transactional(readOnly = true)
    public List<UserSubscription> history(User user) { return subRepo.findByUserOrderByStartDateDesc(user); }

    /** Simulated subscription payment: records a PAID payment and activates the plan for 30 days. */
    @Transactional
    public String subscribe(User user, Long planId) {
        if (user.getRole() != Role.FARMER && user.getRole() != Role.DELIVERY_PARTNER)
            throw new BusinessException("Only farmers and delivery partners can subscribe to plans.");
        SubscriptionPlan plan = planRepo.findById(planId).orElseThrow(() -> new BusinessException("Plan not found."));
        if (!plan.isActive()) throw new BusinessException("This plan is not available.");

        List<UserSubscription> existing = subRepo.findByUserAndActiveTrue(user);
        existing.forEach(s -> s.setActive(false));
        subRepo.saveAll(existing);

        if (plan.getMonthlyPrice().signum() == 0) {
            return "You are now on the " + plan.getName() + " plan.";
        }
        UserSubscription sub = new UserSubscription();
        sub.setUser(user);
        sub.setPlan(plan);
        sub.setStartDate(LocalDate.now());
        sub.setEndDate(LocalDate.now().plusDays(30));
        subRepo.save(sub);

        Payment p = new Payment();
        p.setUser(user);
        p.setType(PaymentType.SUBSCRIPTION);
        p.setMethod(PaymentMethod.SIMULATED);
        p.setAmount(plan.getMonthlyPrice());
        p.setStatus(PaymentStatus.PAID);
        p.setPaidAt(java.time.LocalDateTime.now());
        p.setDescription(plan.getName() + " plan, 30 days");
        paymentRepo.save(p);
        notifications.notify(user, "Your " + plan.getName() + " plan is active until " + sub.getEndDate() + ".", "/subscription");
        return "Subscribed to the " + plan.getName() + " plan until " + sub.getEndDate() + ".";
    }
}
