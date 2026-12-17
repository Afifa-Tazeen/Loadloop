package com.loadloop.entity;

/**
 * Account roles supported by LoadLoop.
 */
public enum Role {
    TRUCK_OWNER("Truck Owner"),
    BUSINESS_OWNER("Business Owner");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
