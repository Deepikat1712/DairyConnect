package com.dairyconnect.service;

import com.dairyconnect.entity.PlatformSetting;
import com.dairyconnect.entity.Role;
import com.dairyconnect.exception.BusinessException;
import com.dairyconnect.repository.PlatformSettingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/** Business prices live in the database so Admin can change them without touching source code. */
@Service
@RequiredArgsConstructor
public class PlatformSettingsService {
    public static final String FEE_FARMER = "registration.fee.farmer";
    public static final String FEE_CONSUMER = "registration.fee.consumer";
    public static final String FEE_PARTNER = "registration.fee.partner";
    public static final String DELIVERY_CHARGE = "delivery.charge";
    public static final String COMMISSION_PERCENT = "delivery.commission.percent";
    public static final String PERFORMANCE_PERCENT = "performance.charge.percent";

    /** key -> default value */
    public static final Map<String, String> DEFAULTS = new LinkedHashMap<>();
    /** key -> label shown on the admin page */
    public static final Map<String, String> LABELS = new LinkedHashMap<>();
    static {
        DEFAULTS.put(FEE_FARMER, "20");            LABELS.put(FEE_FARMER, "Farmer registration fee (₹)");
        DEFAULTS.put(FEE_CONSUMER, "10");          LABELS.put(FEE_CONSUMER, "Consumer registration fee (₹)");
        DEFAULTS.put(FEE_PARTNER, "20");           LABELS.put(FEE_PARTNER, "Delivery partner registration fee (₹)");
        DEFAULTS.put(DELIVERY_CHARGE, "20");       LABELS.put(DELIVERY_CHARGE, "Delivery charge per order (₹)");
        DEFAULTS.put(COMMISSION_PERCENT, "5");     LABELS.put(COMMISSION_PERCENT, "Delivery commission (% of delivery charge)");
        DEFAULTS.put(PERFORMANCE_PERCENT, "3");    LABELS.put(PERFORMANCE_PERCENT, "Performance charge for farmers (% of eligible earnings)");
    }

    private final PlatformSettingRepository repo;

    @Transactional
    public void ensureDefaults() {
        DEFAULTS.forEach((k, v) -> {
            if (repo.findBySettingKey(k).isEmpty()) {
                PlatformSetting s = new PlatformSetting();
                s.setSettingKey(k);
                s.setSettingValue(v);
                repo.save(s);
            }
        });
    }

    @Transactional(readOnly = true)
    public BigDecimal getDecimal(String key) {
        String v = repo.findBySettingKey(key).map(PlatformSetting::getSettingValue).orElse(DEFAULTS.get(key));
        return new BigDecimal(v);
    }

    @Transactional(readOnly = true)
    public Map<String, String> all() {
        Map<String, String> m = new LinkedHashMap<>();
        DEFAULTS.keySet().forEach(k -> m.put(k, getDecimal(k).toPlainString()));
        return m;
    }

    public BigDecimal registrationFee(Role role) {
        return switch (role) {
            case FARMER -> getDecimal(FEE_FARMER);
            case CONSUMER -> getDecimal(FEE_CONSUMER);
            case DELIVERY_PARTNER -> getDecimal(FEE_PARTNER);
            default -> BigDecimal.ZERO;
        };
    }

    public BigDecimal deliveryCharge() { return getDecimal(DELIVERY_CHARGE); }
    public BigDecimal commissionPercent() { return getDecimal(COMMISSION_PERCENT); }
    public BigDecimal performancePercent() { return getDecimal(PERFORMANCE_PERCENT); }

    @Transactional
    public void update(Map<String, String> form) {
        for (String key : DEFAULTS.keySet()) {
            String raw = form.get(key);
            if (raw == null || raw.isBlank()) continue;
            BigDecimal v;
            try { v = new BigDecimal(raw.trim()); }
            catch (NumberFormatException e) { throw new BusinessException("'" + LABELS.get(key) + "' must be a number."); }
            if (v.signum() < 0) throw new BusinessException("'" + LABELS.get(key) + "' cannot be negative.");
            if (key.endsWith("percent") && v.compareTo(BigDecimal.valueOf(100)) > 0)
                throw new BusinessException("'" + LABELS.get(key) + "' cannot be more than 100.");
            PlatformSetting s = repo.findBySettingKey(key).orElseGet(() -> {
                PlatformSetting n = new PlatformSetting();
                n.setSettingKey(key);
                return n;
            });
            s.setSettingValue(v.stripTrailingZeros().toPlainString());
            repo.save(s);
        }
    }
}
