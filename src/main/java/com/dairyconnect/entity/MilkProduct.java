package com.dairyconnect.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;

@Entity
@Table(name = "milk_products", uniqueConstraints = @UniqueConstraint(name = "uk_product_farmer_type", columnNames = {"farmer_id", "milk_type"}))
@Getter @Setter @NoArgsConstructor
public class MilkProduct {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "farmer_id")
    private FarmerProfile farmer;
    @Enumerated(EnumType.STRING) @Column(name = "milk_type", nullable = false, length = 10)
    private MilkType milkType;
    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal pricePerLitre;
    private boolean active = true;
}
