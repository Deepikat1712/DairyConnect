package com.dairyconnect.repository;

import com.dairyconnect.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.*;

public interface MilkProductRepository extends JpaRepository<MilkProduct, Long> {
    List<MilkProduct> findByFarmer(FarmerProfile farmer);
    Optional<MilkProduct> findByFarmerAndMilkType(FarmerProfile farmer, MilkType milkType);
    List<MilkProduct> findByActiveTrue();
}
