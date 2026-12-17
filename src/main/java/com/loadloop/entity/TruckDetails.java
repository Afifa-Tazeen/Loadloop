package com.loadloop.entity;

import com.loadloop.util.LocationNormalizer;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Vehicle profile and live availability details for a Truck Owner.
 */
@Entity
@Table(name = "truck_details", indexes = {
        @Index(name = "idx_truck_reg_number", columnList = "registration_number", unique = true),
        @Index(name = "idx_truck_vehicle_type", columnList = "vehicle_type"),
        @Index(name = "idx_truck_norm_location", columnList = "normalized_current_location"),
        @Index(name = "idx_truck_available", columnList = "available")
})
public class TruckDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false, unique = true)
    private User owner;

    @Column(name = "registration_number", nullable = false, unique = true, length = 50)
    private String registrationNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 40)
    private VehicleType vehicleType;

    @Column(name = "capacity_tons", nullable = false, precision = 8, scale = 2)
    private BigDecimal capacityTons;

    @Column(name = "current_location", nullable = false, length = 120)
    private String currentLocation;

    @Column(name = "normalized_current_location", nullable = false, length = 120)
    private String normalizedCurrentLocation;

    @Column(name = "preferred_destination", length = 120)
    private String preferredDestination;

    @Column(name = "normalized_preferred_destination", length = 120)
    private String normalizedPreferredDestination;

    @Column(nullable = false)
    private boolean available = true;

    @Column(name = "fuel_efficiency_kmpl", precision = 5, scale = 2)
    private BigDecimal fuelEfficiencyKmpl = new BigDecimal("4.50");

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public TruckDetails() {
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        normalizeLocations();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        normalizeLocations();
    }

    public void normalizeLocations() {
        this.normalizedCurrentLocation = LocationNormalizer.normalize(this.currentLocation);
        this.normalizedPreferredDestination = LocationNormalizer.normalize(this.preferredDestination);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getOwner() {
        return owner;
    }

    public void setOwner(User owner) {
        this.owner = owner;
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
        this.normalizedCurrentLocation = LocationNormalizer.normalize(currentLocation);
    }

    public String getNormalizedCurrentLocation() {
        return normalizedCurrentLocation;
    }

    public void setNormalizedCurrentLocation(String normalizedCurrentLocation) {
        this.normalizedCurrentLocation = normalizedCurrentLocation;
    }

    public String getPreferredDestination() {
        return preferredDestination;
    }

    public void setPreferredDestination(String preferredDestination) {
        this.preferredDestination = preferredDestination;
        this.normalizedPreferredDestination = LocationNormalizer.normalize(preferredDestination);
    }

    public String getNormalizedPreferredDestination() {
        return normalizedPreferredDestination;
    }

    public void setNormalizedPreferredDestination(String normalizedPreferredDestination) {
        this.normalizedPreferredDestination = normalizedPreferredDestination;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public BigDecimal getFuelEfficiencyKmpl() {
        return fuelEfficiencyKmpl;
    }

    public void setFuelEfficiencyKmpl(BigDecimal fuelEfficiencyKmpl) {
        this.fuelEfficiencyKmpl = fuelEfficiencyKmpl;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
