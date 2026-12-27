package com.dairyconnect.repository;

import com.dairyconnect.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.*;

public interface UserSubscriptionRepository extends JpaRepository<UserSubscription, Long> {
    Optional<UserSubscription> findFirstByUserAndActiveTrueAndEndDateGreaterThanEqualOrderByEndDateDesc(User user, LocalDate today);
    List<UserSubscription> findByUserAndActiveTrue(User user);
    List<UserSubscription> findByUserOrderByStartDateDesc(User user);
}
