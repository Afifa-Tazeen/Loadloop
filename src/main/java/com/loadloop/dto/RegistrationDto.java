package com.loadloop.dto;

import com.loadloop.entity.Role;
import com.loadloop.entity.VehicleType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/**
 * Form DTO for registering either a Truck Owner or a Business Owner.
 */
public class RegistrationDto {

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
    private String fullName;

    @NotBlank(message = "Email address is required")
    @Email(message = "Please enter a valid email address")
    @Size(max = 160)
    private String email;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9+\\-\\s()]{7,20}$", message = "Please enter a valid phone number")
    private String phone;

    @NotBlank(message = "Password is required")
    @Size(min = 6, max = 64, message = "Password must be at least 6 characters")
    private String password;

    @NotBlank(message = "Please confirm your password")
    private String confirmPassword;

    @NotNull(message = "Please select your account type")
    private Role role = Role.TRUCK_OWNER;

    @Size(max = 100)
    private String city;

    // Business Owner field
    @Size(max = 150)
    private String companyName;

    // Truck Owner fields
    @Size(max = 50)
    private String registrationNumber;

    private VehicleType vehicleType = VehicleType.CONTAINER_20FT;

    @DecimalMin(value = "0.5", message = "Truck capacity must be at least 0.5 tons")
    @DecimalMax(value = "100.0", message = "Truck capacity cannot exceed 100 tons")
    private BigDecimal capacityTons = new BigDecimal("10.0");

    @Size(max = 120)
    private String currentLocation;

    @Size(max = 120)
    private String preferredDestination;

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

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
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
}
