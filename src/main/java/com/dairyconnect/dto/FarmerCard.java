package com.dairyconnect.dto;

import com.dairyconnect.entity.MilkType;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

/** Public view of a farmer's milk product. Never contains the exact address. */
@Getter @Setter
public class FarmerCard {
    private Long productId;
    private Long farmerId;
    private String farmName;
    private String village;
    private String area;
    private String city;
    private String district;
    private String pincode;
    private MilkType milkType;
    private BigDecimal pricePerLitre;
    private BigDecimal morningRemaining = BigDecimal.ZERO;
    private BigDecimal eveningRemaining = BigDecimal.ZERO;
    /** Remaining litres for the requested slot (or morning + evening when no slot was asked). */
    private BigDecimal slotRemaining = BigDecimal.ZERO;
    private double rating;
    private long ratingCount;
}
