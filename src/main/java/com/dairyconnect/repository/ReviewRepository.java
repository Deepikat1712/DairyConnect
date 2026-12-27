package com.dairyconnect.repository;

import com.dairyconnect.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.*;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByConsumerOrderByCreatedAtDesc(User consumer);
    List<Review> findByRevieweeOrderByCreatedAtDesc(User reviewee);
    boolean existsByBookingAndTarget(Booking booking, ReviewTarget target);
    List<Review> findByBooking(Booking booking);
    long countByReviewee(User reviewee);

    @Query("select avg(r.rating) from Review r where r.reviewee = :user")
    Double averageFor(@Param("user") User user);
}
