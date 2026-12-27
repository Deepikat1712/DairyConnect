package com.dairyconnect.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

/** One form class shared by the farmer, consumer and delivery partner profile pages. */
@Getter @Setter
public class ProfileForm {
    @NotBlank(message = "Full name is required")
    @Size(max = 100, message = "Name can have at most 100 characters")
    private String fullName;

    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid 10-digit Indian mobile number")
    private String phone;

    @Pattern(regexp = "^$|^[1-9]\\d{5}$", message = "Pincode must be 6 digits")
    private String pincode;

    @Size(max = 120) private String farmName;
    @Size(max = 80) private String village;
    @Size(max = 80) private String area;
    @Size(max = 80) private String city;
    @Size(max = 80) private String district;
    @Size(max = 300) private String addressLine;
    @Size(max = 500) private String description;
    private Double latitude;
    private Double longitude;
    @Size(max = 150) private String serviceArea;
    @Size(max = 40) private String vehicleType;
}
