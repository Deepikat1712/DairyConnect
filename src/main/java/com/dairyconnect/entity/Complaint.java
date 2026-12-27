package com.dairyconnect.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "complaints", indexes = @Index(name = "idx_complaint_user", columnList = "user_id"))
@Getter @Setter @NoArgsConstructor
public class Complaint {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "user_id")
    private User user;
    @Column(nullable = false, length = 150)
    private String subject;
    @Column(nullable = false, length = 2000)
    private String description;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private ComplaintStatus status = ComplaintStatus.OPEN;
    @Column(length = 1000)
    private String adminResponse;
    private LocalDateTime createdAt = LocalDateTime.now();
}
