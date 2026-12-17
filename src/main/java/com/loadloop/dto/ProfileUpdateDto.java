package com.loadloop.dto;

import com.loadloop.entity.VehicleType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/**
 * Validated form DTO for updating user and truck/company profile information.
 */
public class ProfileUpdateDto {

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 120)
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Please enter a valid email address")
    @Size(max = 160)
    private String email;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9+\\-\\s()]{7,20}$", message = "Please enter a valid phone number")
    private String phone;

    @Size(max = 100)
    private String city;

    @Size(max = 500)
    private String bio;

    @Size(max = 150)
    private String companyName;

    // Truck Owner fields
    @Size(max = 50)
    private String registrationNumber;

    private VehicleType vehicleType;

    @DecimalMin(value = "0.5", message = "Capacity must be at least 0.5 tons")
    @DecimalMax(value = "100.0")
    private BigDecimal capacityTons;

    @Size(max = 120)
    private String currentLocation;

    @Size(max = 120)
    private String preferredDestination;

    private boolean available = true;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(VehicleType vehicleType) {
        this.vehicleType = vehicleType;
    }

    public BigDecimal getCapacityTons() {
        return capacityTons;
    }

    public void setCapacityTons(BigDecimal capacityTons) {
        this.capacityTons = capacityTons;
    }

    public String getCurrentLocation() {
        return currentLocation;
    }

    public void setCurrentLocation(String currentLocation) {
        this.currentLocation = currentLocation;
    }

    public String getPreferredDestination() {
        return preferredDestination;
    }

    public void setPreferredDestination(String preferredDestination) {
        this.preferredDestination = preferredDestination;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}
