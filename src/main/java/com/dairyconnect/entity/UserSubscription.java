package com.dairyconnect.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDate;

@Entity
@Table(name = "user_subscriptions", indexes = @Index(name = "idx_sub_user", columnList = "user_id"))
@Getter @Setter @NoArgsConstructor
public class UserSubscription {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "user_id")
    private User user;
    @ManyToOne(optional = false) @JoinColumn(name = "plan_id")
    private SubscriptionPlan plan;
    private LocalDate startDate;
    private LocalDate endDate;
    private boolean active = true;
}
