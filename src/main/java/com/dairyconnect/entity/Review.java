package com.dairyconnect.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "reviews", uniqueConstraints = @UniqueConstraint(name = "uk_review", columnNames = {"booking_id", "target"}),
        indexes = @Index(name = "idx_review_reviewee", columnList = "reviewee_id"))
@Getter @Setter @NoArgsConstructor
public class Review {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "booking_id")
    private Booking booking;
    @ManyToOne(optional = false) @JoinColumn(name = "consumer_id")
    private User consumer;
    @ManyToOne(optional = false) @JoinColumn(name = "reviewee_id")
    private User reviewee;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private ReviewTarget target;
    @Column(nullable = false)
    private int rating;
    @Column(length = 500)
    private String reviewText;
    private LocalDateTime createdAt = LocalDateTime.now();
}
