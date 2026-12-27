package com.dairyconnect.dto;

import com.dairyconnect.entity.Role;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class RegistrationForm {
    private Role role;

    @NotBlank(message = "Full name is required")
    @Size(max = 100, message = "Name can have at most 100 characters")
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address")
    @Size(max = 150)
    private String email;

    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid 10-digit Indian mobile number")
    private String phone;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 60, message = "Password must be 8 to 60 characters")
    private String password;

    @NotBlank(message = "Please confirm your password")
    private String confirmPassword;

    @AssertTrue(message = "Please confirm the (simulated) registration fee payment")
    private boolean feeAccepted;

    // role specific
    private String farmName;
    private String village;
    private String area;
    private String city;
    private String district;
    private String pincode;
    private String addressLine;
    private String serviceArea;
    private String vehicleType;
}
