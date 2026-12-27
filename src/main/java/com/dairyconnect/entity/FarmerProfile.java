package com.dairyconnect.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "farmer_profiles", indexes = {
        @Index(name = "idx_farmer_pincode", columnList = "pincode"),
        @Index(name = "idx_farmer_city", columnList = "city")})
@Getter @Setter @NoArgsConstructor
public class FarmerProfile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(optional = false) @JoinColumn(name = "user_id", unique = true)
    private User user;
    @Column(length = 120) private String farmName;
    @Column(length = 80) private String village;
    @Column(length = 80) private String area;
    @Column(length = 80) private String city;
    @Column(length = 80) private String district;
    @Column(length = 6) private String pincode;
    /** Exact address: private, only shown after a confirmed booking or collection request. */
    @Column(length = 300) private String addressLine;
    private Double latitude;
    private Double longitude;
    @Column(length = 500) private String description;

    public String getPublicLocation() {
        StringBuilder sb = new StringBuilder();
        for (String s : new String[]{village, area, city}) {
            if (s != null && !s.isBlank()) { if (sb.length() > 0) sb.append(", "); sb.append(s); }
        }
        return sb.toString();
    }
}
