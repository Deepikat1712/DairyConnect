package com.dairyconnect.repository;

import com.dairyconnect.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.*;

public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, Long> {
    List<SubscriptionPlan> findByActiveTrueOrderByMonthlyPriceAsc();
    List<SubscriptionPlan> findAllByOrderByMonthlyPriceAsc();
    Optional<SubscriptionPlan> findFirstByActiveTrueOrderByMonthlyPriceAscIdAsc();
    boolean existsByNameIgnoreCase(String name);
}
