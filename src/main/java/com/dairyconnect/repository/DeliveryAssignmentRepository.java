package com.dairyconnect.repository;

import com.dairyconnect.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.*;

public interface DeliveryAssignmentRepository extends JpaRepository<DeliveryAssignment, Long> {
    List<DeliveryAssignment> findByFarmerOrderByRequestedAtDesc(FarmerProfile farmer);
    List<DeliveryAssignment> findByBookingOrderByRequestedAtDesc(Booking booking);
    List<DeliveryAssignment> findByBookingAndStatus(Booking booking, AssignmentStatus status);
    long countByFarmerAndStatus(FarmerProfile farmer, AssignmentStatus status);
}
