package com.loadloop.entity;

/**
 * Lifecycle statuses for a posted load and its active trip.
 */
public enum LoadStatus {
    AVAILABLE("Available", 1),
    ACCEPTED("Accepted", 2),
    PICKED_UP("Picked Up", 3),
    IN_TRANSIT("In Transit", 4),
    DELIVERED("Delivered", 5),
    CANCELLED("Cancelled", 0);

    private final String displayName;
    private final int progressStep;

    LoadStatus(String displayName, int progressStep) {
        this.displayName = displayName;
        this.progressStep = progressStep;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getProgressStep() {
        return progressStep;
    }

    /**
     * Returns the next allowed forward transition for an assigned truck owner.
     */
    public LoadStatus nextDriverStatus() {
        return switch (this) {
            case ACCEPTED -> PICKED_UP;
            case PICKED_UP -> IN_TRANSIT;
            case IN_TRANSIT -> DELIVERED;
            default -> null;
        };
    }

    public boolean canTransitionTo(LoadStatus target) {
        if (target == null) {
            return false;
        }
        return switch (this) {
            case AVAILABLE -> target == ACCEPTED || target == CANCELLED;
            case ACCEPTED -> target == PICKED_UP || target == CANCELLED;
            case PICKED_UP -> target == IN_TRANSIT;
            case IN_TRANSIT -> target == DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }
}
