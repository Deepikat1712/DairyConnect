package com.dairyconnect.repository;

import com.dairyconnect.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.*;

public interface CommissionTransactionRepository extends JpaRepository<CommissionTransaction, Long> {
    List<CommissionTransaction> findByUserOrderByCreatedAtDesc(User user);
    List<CommissionTransaction> findAllByOrderByCreatedAtDesc();
}
