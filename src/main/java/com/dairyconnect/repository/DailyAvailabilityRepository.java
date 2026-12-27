package com.dairyconnect.repository;

import com.dairyconnect.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.*;

public interface DailyAvailabilityRepository extends JpaRepository<DailyAvailability, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from DailyAvailability a where a.product = :product and a.availableDate = :date and a.slot = :slot")
    Optional<DailyAvailability> lockFor(@Param("product") MilkProduct product, @Param("date") LocalDate date, @Param("slot") TimeSlot slot);

    Optional<DailyAvailability> findByProductAndAvailableDateAndSlot(MilkProduct product, LocalDate date, TimeSlot slot);

    List<DailyAvailability> findByAvailableDate(LocalDate date);

    List<DailyAvailability> findByProductAndAvailableDateGreaterThanEqualOrderByAvailableDateAscSlotAsc(MilkProduct product, LocalDate date);
}
