package com.dairyconnect.service;

import com.dairyconnect.entity.*;
import com.dairyconnect.exception.BusinessException;
import com.dairyconnect.repository.BookingRepository;
import com.dairyconnect.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {
    private final ReviewRepository reviewRepo;
    private final BookingRepository bookingRepo;
    private final NotificationService notifications;

    @Transactional
    public void submit(User consumer, Long bookingId, ReviewTarget target, int rating, String text) {
        Booking b = bookingRepo.findById(bookingId).orElseThrow(() -> new BusinessException("Order not found."));
        if (!b.getConsumer().getId().equals(consumer.getId())) throw new AccessDeniedException("Not your order");
        if (!b.isCompleted()) throw new BusinessException("You can review only after the order is completed.");
        if (rating < 1 || rating > 5) throw new BusinessException("Rating must be between 1 and 5.");
        if (text != null && text.length() > 500) throw new BusinessException("Review can have at most 500 characters.");
        User reviewee;
        if (target == ReviewTarget.FARMER) {
            if (b.getFarmer() == null) throw new BusinessException("This order has no farmer to review.");
            reviewee = b.getFarmer().getUser();
        } else {
            if (b.getDeliveryPartner() == null) throw new BusinessException("This order had no delivery partner.");
            reviewee = b.getDeliveryPartner();
        }
        if (reviewRepo.existsByBookingAndTarget(b, target)) throw new BusinessException("You have already reviewed this order.");
        Review r = new Review();
        r.setBooking(b);
        r.setConsumer(consumer);
        r.setReviewee(reviewee);
        r.setTarget(target);
        r.setRating(rating);
        r.setReviewText(text == null || text.isBlank() ? null : text.trim());
        reviewRepo.save(r);
        notifications.notify(reviewee, "You received a " + rating + "-star rating for order #" + b.getId() + ".", null);
    }

    @Transactional(readOnly = true)
    public double average(User user) {
        Double d = reviewRepo.averageFor(user);
        return d == null ? 0 : d;
    }

    @Transactional(readOnly = true)
    public long count(User user) { return reviewRepo.countByReviewee(user); }

    @Transactional(readOnly = true)
    public List<Review> received(User user) { return reviewRepo.findByRevieweeOrderByCreatedAtDesc(user); }

    @Transactional(readOnly = true)
    public List<Review> given(User consumer) { return reviewRepo.findByConsumerOrderByCreatedAtDesc(consumer); }
}
