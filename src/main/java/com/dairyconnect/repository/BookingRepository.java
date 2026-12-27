package com.dairyconnect.repository;

import com.dairyconnect.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.*;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    List<Booking> findByConsumerOrderByCreatedAtDesc(User consumer);
    List<Booking> findByFarmerOrderByCreatedAtDesc(FarmerProfile farmer);
    List<Booking> findByDeliveryPartnerOrderByCreatedAtDesc(User partner);
    List<Booking> findByStatusOrderByCreatedAtAsc(BookingStatus status);
    List<Booking> findAllByOrderByCreatedAtDesc();
    long countByStatus(BookingStatus status);
    long countByCompletedAtIsNotNull();
    long countByFulfillmentAndCompletedAtIsNotNull(FulfillmentType type);
}
