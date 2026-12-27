package com.dairyconnect.service;

import com.dairyconnect.entity.User;
import com.dairyconnect.util.Money;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;

/** All platform charge calculations in one place. */
@Service
@RequiredArgsConstructor
public class ChargeService {
    private final PlatformSettingsService settings;
    private final SubscriptionService subscriptions;

    /** Commission on a delivery charge. Example: ₹20 at 5% gives ₹1.00. Zero if the partner's plan replaces it. */
    public BigDecimal deliveryCommission(User partner, BigDecimal deliveryCharge) {
        if (subscriptions.waivesCommission(partner)) return BigDecimal.ZERO.setScale(2);
        return Money.percentOf(deliveryCharge, settings.commissionPercent());
    }

    /** Performance charge on a farmer's eligible (gross) milk earnings. Example: ₹2,000 at 3% gives ₹60.00. */
    public BigDecimal farmerCharge(User farmer, BigDecimal milkAmount) {
        if (subscriptions.waivesCommission(farmer)) return BigDecimal.ZERO.setScale(2);
        return Money.percentOf(milkAmount, settings.performancePercent());
    }
}
