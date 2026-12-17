package com.loadloop.dto;

import com.loadloop.entity.VehicleType;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Validated form DTO for posting or editing a transportation load.
 */
public class LoadFormDto {

    private Long id;

    @Size(max = 160, message = "Load title must be under 160 characters")
    private String title;

    @NotBlank(message = "Pickup location is required")
    @Size(min = 2, max = 120, message = "Pickup location must be between 2 and 120 characters")
    private String pickupLocation;

    @NotBlank(message = "Destination is required")
    @Size(min = 2, max = 120, message = "Destination must be between 2 and 120 characters")
    private String destination;

    @DecimalMin(value = "5.0", message = "Distance must be at least 5 km")
    @DecimalMax(value = "10000.0", message = "Distance cannot exceed 10,000 km")
    private BigDecimal distanceKm;

    @NotBlank(message = "Goods description is required")
    @Size(min = 5, max = 2000, message = "Please provide at least 5 characters describing the goods")
    private String goodsDescription;

    @NotNull(message = "Goods weight is required")
    @DecimalMin(value = "0.1", message = "Weight must be at least 0.1 tons")
    @DecimalMax(value = "80.0", message = "Weight cannot exceed 80 tons")
    private BigDecimal goodsWeightTons;

    @NotNull(message = "Required vehicle type must be selected")
    private VehicleType requiredVehicleType;

    @NotNull(message = "Expected payment is required")
    @DecimalMin(value = "500.0", message = "Expected payment must be at least ₹500")
    @DecimalMax(value = "5000000.0", message = "Expected payment is out of range")
    private BigDecimal expectedPayment;

    @NotNull(message = "Pickup date is required")
    @FutureOrPresent(message = "Pickup date cannot be in the past")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate pickupDate;

    @Size(max = 2000, message = "Additional instructions cannot exceed 2000 characters")
    private String additionalInstructions;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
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
}
