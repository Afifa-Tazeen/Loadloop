package com.loadloop.entity;

/**
 * Standardized commercial vehicle types supported on LoadLoop.
 * Compatibility groups allow larger enclosed or general-purpose trucks
 * to also handle compatible lighter loads when appropriate.
 */
public enum VehicleType {
    MINI_TRUCK("Mini Truck (1-2T)", 2.5, "LIGHT"),
    PICKUP_VAN("Pickup Van (1.5-3T)", 3.5, "LIGHT"),
    LIGHT_COMMERCIAL("LCV 14ft (3-6T)", 6.5, "MEDIUM"),
    CONTAINER_20FT("20ft Container (7-12T)", 12.0, "CONTAINER"),
    CONTAINER_32FT("32ft Multi-Axle Container (14-20T)", 20.0, "CONTAINER"),
    FLATBED("Open Flatbed (10-22T)", 22.0, "OPEN"),
    REFRIGERATED("Refrigerated Reefer (5-15T)", 15.0, "COLD_CHAIN"),
    TANKER("Liquid / Bulk Tanker (12-25T)", 25.0, "TANKER"),
    TRAILER("Heavy Trailer (20-35T)", 35.0, "HEAVY");

    private final String displayName;
    private final double typicalMaxTons;
    private final String compatibilityGroup;

    VehicleType(String displayName, double typicalMaxTons, String compatibilityGroup) {
        this.displayName = displayName;
        this.typicalMaxTons = typicalMaxTons;
        this.compatibilityGroup = compatibilityGroup;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getTypicalMaxTons() {
        return typicalMaxTons;
    }

    public String getCompatibilityGroup() {
        return compatibilityGroup;
    }

    /**
     * Checks whether a truck of this type can serve a load requiring the target type.
     */
    public boolean isCompatibleWith(VehicleType required) {
        if (required == null) {
            return true;
        }
        if (this == required) {
            return true;
        }
        // Cold-chain and tanker require dedicated equipment
        if (required == REFRIGERATED || required == TANKER) {
            return false;
        }
        // Larger container can carry smaller container or medium LCV goods
        if (this == CONTAINER_32FT && (required == CONTAINER_20FT || required == LIGHT_COMMERCIAL)) {
            return true;
        }
        if (this == CONTAINER_20FT && (required == LIGHT_COMMERCIAL || required == PICKUP_VAN || required == MINI_TRUCK)) {
            return true;
        }
        if (this == LIGHT_COMMERCIAL && (required == PICKUP_VAN || required == MINI_TRUCK)) {
            return true;
        }
        if (this == TRAILER && required == FLATBED) {
            return true;
        }
        return this.compatibilityGroup.equals(required.compatibilityGroup)
                && this.typicalMaxTons >= required.typicalMaxTons;
    }
}
