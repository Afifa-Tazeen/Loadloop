package com.loadloop.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Audit trail of every status transition during a load's trip lifecycle.
 */
@Entity
@Table(name = "trip_history", indexes = {
        @Index(name = "idx_trip_history_load_time", columnList = "load_id, created_at"),
        @Index(name = "idx_trip_history_truck_owner", columnList = "truck_owner_id")
})
public class TripHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "load_id", nullable = false)
    private Load load;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "truck_owner_id")
    private User truckOwner;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 30)
    private LoadStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 30)
    private LoadStatus newStatus;

    @Column(name = "location_note", length = 160)
    private String locationNote;

    @Column(length = 255)
    private String remarks;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "updated_by_id", nullable = false)
    private User updatedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public TripHistory() {
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Load getLoad() {
        return load;
    }

    public void setLoad(Load load) {
        this.load = load;
    }

    public User getTruckOwner() {
        return truckOwner;
    }

    public void setTruckOwner(User truckOwner) {
        this.truckOwner = truckOwner;
    }

    public LoadStatus getPreviousStatus() {
        return previousStatus;
    }

    public void setPreviousStatus(LoadStatus previousStatus) {
        this.previousStatus = previousStatus;
    }

    public LoadStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(LoadStatus newStatus) {
        this.newStatus = newStatus;
    }

    public String getLocationNote() {
        return locationNote;
    }

    public void setLocationNote(String locationNote) {
        this.locationNote = locationNote;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public User getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(User updatedBy) {
        this.updatedBy = updatedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
