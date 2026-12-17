package com.loadloop.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Tracks computed load-to-truck match suggestions and confirmed acceptances.
 */
@Entity
@Table(name = "load_matches",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_load_match_load_truck", columnNames = {"load_id", "truck_owner_id"})
        },
        indexes = {
                @Index(name = "idx_load_matches_owner_status", columnList = "truck_owner_id, match_status"),
                @Index(name = "idx_load_matches_score", columnList = "match_score")
        })
public class LoadMatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "load_id", nullable = false)
    private Load load;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "truck_owner_id", nullable = false)
    private User truckOwner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "truck_details_id")
    private TruckDetails truckDetails;

    @Column(name = "match_score", nullable = false)
    private int matchScore;

    @Column(name = "match_reason", length = 255)
    private String matchReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "match_status", nullable = false, length = 30)
    private MatchStatus matchStatus = MatchStatus.SUGGESTED;

    @Column(name = "matched_at", nullable = false, updatable = false)
    private LocalDateTime matchedAt;

    @Column(name = "accepted_at")
    private LocalDateTime acceptedAt;

    public LoadMatch() {
    }

    @PrePersist
    protected void onCreate() {
        if (this.matchedAt == null) {
            this.matchedAt = LocalDateTime.now();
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

    public TruckDetails getTruckDetails() {
        return truckDetails;
    }

    public void setTruckDetails(TruckDetails truckDetails) {
        this.truckDetails = truckDetails;
    }

    public int getMatchScore() {
        return matchScore;
    }

    public void setMatchScore(int matchScore) {
        this.matchScore = matchScore;
    }

    public String getMatchReason() {
        return matchReason;
    }

    public void setMatchReason(String matchReason) {
        this.matchReason = matchReason;
    }

    public MatchStatus getMatchStatus() {
        return matchStatus;
    }

    public void setMatchStatus(MatchStatus matchStatus) {
        this.matchStatus = matchStatus;
    }

    public LocalDateTime getMatchedAt() {
        return matchedAt;
    }

    public void setMatchedAt(LocalDateTime matchedAt) {
        this.matchedAt = matchedAt;
    }

    public LocalDateTime getAcceptedAt() {
        return acceptedAt;
    }

    public void setAcceptedAt(LocalDateTime acceptedAt) {
        this.acceptedAt = acceptedAt;
    }
}
