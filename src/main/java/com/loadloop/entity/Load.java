package com.loadloop.entity;

import com.loadloop.util.LocationNormalizer;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Represents a cargo load posted by a Business Owner for return-trip truck matching.
 */
@Entity
@Table(name = "loads", indexes = {
        @Index(name = "idx_loads_status", columnList = "status"),
        @Index(name = "idx_loads_norm_pickup", columnList = "normalized_pickup_location"),
        @Index(name = "idx_loads_norm_dest", columnList = "normalized_destination"),
        @Index(name = "idx_loads_vehicle_type", columnList = "required_vehicle_type"),
        @Index(name = "idx_loads_pickup_date", columnList = "pickup_date"),
        @Index(name = "idx_loads_business_owner", columnList = "business_owner_id"),
        @Index(name = "idx_loads_truck_owner", columnList = "assigned_truck_owner_id")
})
public class Load {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_owner_id", nullable = false)
    private User businessOwner;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(name = "pickup_location", nullable = false, length = 120)
    private String pickupLocation;

    @Column(name = "normalized_pickup_location", nullable = false, length = 120)
    private String normalizedPickupLocation;

    @Column(nullable = false, length = 120)
    private String destination;

    @Column(name = "normalized_destination", nullable = false, length = 120)
    private String normalizedDestination;

    @Column(name = "distance_km", nullable = false, precision = 8, scale = 2)
    private BigDecimal distanceKm;

    @Column(name = "goods_description", nullable = false, columnDefinition = "TEXT")
    private String goodsDescription;

    @Column(name = "goods_weight_tons", nullable = false, precision = 8, scale = 2)
    private BigDecimal goodsWeightTons;

    @Enumerated(EnumType.STRING)
    @Column(name = "required_vehicle_type", nullable = false, length = 40)
    private VehicleType requiredVehicleType;

    @Column(name = "expected_payment", nullable = false, precision = 12, scale = 2)
    private BigDecimal expectedPayment;

    @Column(name = "pickup_date", nullable = false)
    private LocalDate pickupDate;

    @Column(name = "additional_instructions", columnDefinition = "TEXT")
    private String additionalInstructions;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private LoadStatus status = LoadStatus.AVAILABLE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_truck_owner_id")
    private User assignedTruckOwner;

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    @Column(name = "estimated_fuel_saved_liters", precision = 8, scale = 2)
    private BigDecimal estimatedFuelSavedLiters;

    @Column(name = "estimated_co2_saved_kg", precision = 8, scale = 2)
    private BigDecimal estimatedCo2SavedKg;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Load() {
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        syncDerivedFields();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        syncDerivedFields();
    }

    public void syncDerivedFields() {
        this.normalizedPickupLocation = LocationNormalizer.normalize(this.pickupLocation);
        this.normalizedDestination = LocationNormalizer.normalize(this.destination);
        if (this.distanceKm != null) {
            BigDecimal fuelSaved = this.distanceKm.multiply(new BigDecimal("0.28"))
                    .setScale(2, RoundingMode.HALF_UP);
            this.estimatedFuelSavedLiters = fuelSaved;
            this.estimatedCo2SavedKg = fuelSaved.multiply(new BigDecimal("2.68"))
                    .setScale(2, RoundingMode.HALF_UP);
        }
        if ((this.title == null || this.title.isBlank()) && this.goodsDescription != null) {
            this.title = this.goodsDescription.length() > 75
                    ? this.goodsDescription.substring(0, 72) + "..."
                    : this.goodsDescription;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getBusinessOwner() {
        return businessOwner;
    }

    public void setBusinessOwner(User businessOwner) {
        this.businessOwner = businessOwner;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getPickupLocation() {
        return pickupLocation;
    }

    public void setPickupLocation(String pickupLocation) {
        this.pickupLocation = pickupLocation;
        this.normalizedPickupLocation = LocationNormalizer.normalize(pickupLocation);
    }

    public String getNormalizedPickupLocation() {
        return normalizedPickupLocation;
    }

    public void setNormalizedPickupLocation(String normalizedPickupLocation) {
        this.normalizedPickupLocation = normalizedPickupLocation;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
        this.normalizedDestination = LocationNormalizer.normalize(destination);
    }

    public String getNormalizedDestination() {
        return normalizedDestination;
    }

    public void setNormalizedDestination(String normalizedDestination) {
        this.normalizedDestination = normalizedDestination;
    }

    public BigDecimal getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(BigDecimal distanceKm) {
        this.distanceKm = distanceKm;
    }

    public String getGoodsDescription() {
        return goodsDescription;
    }

    public void setGoodsDescription(String goodsDescription) {
        this.goodsDescription = goodsDescription;
    }

    public BigDecimal getGoodsWeightTons() {
        return goodsWeightTons;
    }

    public void setGoodsWeightTons(BigDecimal goodsWeightTons) {
        this.goodsWeightTons = goodsWeightTons;
    }

    public VehicleType getRequiredVehicleType() {
        return requiredVehicleType;
    }

    public void setRequiredVehicleType(VehicleType requiredVehicleType) {
        this.requiredVehicleType = requiredVehicleType;
    }

    public BigDecimal getExpectedPayment() {
        return expectedPayment;
    }

    public void setExpectedPayment(BigDecimal expectedPayment) {
        this.expectedPayment = expectedPayment;
    }

    public LocalDate getPickupDate() {
        return pickupDate;
    }

    public void setPickupDate(LocalDate pickupDate) {
        this.pickupDate = pickupDate;
    }

    public String getAdditionalInstructions() {
        return additionalInstructions;
    }

    public void setAdditionalInstructions(String additionalInstructions) {
        this.additionalInstructions = additionalInstructions;
    }

    public LoadStatus getStatus() {
        return status;
    }

    public void setStatus(LoadStatus status) {
        this.status = status;
    }

    public User getAssignedTruckOwner() {
        return assignedTruckOwner;
    }

    public void setAssignedTruckOwner(User assignedTruckOwner) {
        this.assignedTruckOwner = assignedTruckOwner;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public BigDecimal getEstimatedFuelSavedLiters() {
        return estimatedFuelSavedLiters;
    }

    public void setEstimatedFuelSavedLiters(BigDecimal estimatedFuelSavedLiters) {
        this.estimatedFuelSavedLiters = estimatedFuelSavedLiters;
    }

    public BigDecimal getEstimatedCo2SavedKg() {
        return estimatedCo2SavedKg;
    }

    public void setEstimatedCo2SavedKg(BigDecimal estimatedCo2SavedKg) {
        this.estimatedCo2SavedKg = estimatedCo2SavedKg;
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
