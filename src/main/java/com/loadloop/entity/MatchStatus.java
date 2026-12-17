package com.loadloop.entity;

/**
 * Status of a load-to-truck match record.
 */
public enum MatchStatus {
    SUGGESTED("Suggested"),
    ACCEPTED("Accepted"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    SUPERSEDED("Superseded");

    private final String displayName;

    MatchStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
