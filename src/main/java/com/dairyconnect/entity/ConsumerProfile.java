package com.dairyconnect.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "consumer_profiles")
@Getter @Setter @NoArgsConstructor
public class ConsumerProfile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(optional = false) @JoinColumn(name = "user_id", unique = true)
    private User user;
    @Column(length = 300) private String addressLine;
    @Column(length = 80) private String area;
    @Column(length = 80) private String city;
    @Column(length = 80) private String district;
    @Column(length = 6) private String pincode;
}
