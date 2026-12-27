package com.dairyconnect.repository;

import com.dairyconnect.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.*;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop50ByUserOrderByCreatedAtDesc(User user);
    List<Notification> findByUserAndSeenFalse(User user);
    long countByUserAndSeenFalse(User user);
}
