package com.dairyconnect.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "delivery_partner_profiles")
@Getter @Setter @NoArgsConstructor
public class DeliveryPartnerProfile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(optional = false) @JoinColumn(name = "user_id", unique = true)
    private User user;
    @Column(length = 150) private String serviceArea;
    @Column(length = 80) private String city;
    @Column(length = 6) private String pincode;
    @Column(length = 40) private String vehicleType;
    private boolean available = true;
}
