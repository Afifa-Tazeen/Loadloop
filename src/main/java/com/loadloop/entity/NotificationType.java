package com.loadloop.entity;

/**
 * Categories for in-app notifications.
 */
public enum NotificationType {
    NEW_MATCH("New Match"),
    LOAD_ACCEPTED("Load Accepted"),
    STATUS_UPDATE("Trip Update"),
    DELIVERY_COMPLETED("Delivery Completed"),
    SYSTEM("System");

    private final String displayName;

    NotificationType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
