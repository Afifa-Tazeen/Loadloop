package com.loadloop.service;

import com.loadloop.dto.LoadCardView;
import com.loadloop.entity.*;
import com.loadloop.repository.LoadMatchRepository;
import com.loadloop.repository.TruckDetailsRepository;
import com.loadloop.util.LocationNormalizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Intelligent Load Matching Engine.
 * Evaluates vehicle compatibility, payload capacity, normalized pickup proximity,
 * preferred return destination, and truck availability to compute a 0-100 match score.
 */
@Service
public class LoadMatchingService {

    private static final Map<String, Integer> ROUTE_DISTANCE_KM = Map.ofEntries(
            Map.entry("mumbai|pune", 150),
            Map.entry("pune|mumbai", 150),
            Map.entry("mumbai|ahmedabad", 525),
            Map.entry("ahmedabad|mumbai", 525),
            Map.entry("mumbai|bengaluru", 985),
            Map.entry("bengaluru|mumbai", 985),
            Map.entry("mumbai|delhi", 1415),
            Map.entry("delhi|mumbai", 1415),
            Map.entry("bengaluru|chennai", 345),
            Map.entry("chennai|bengaluru", 345),
            Map.entry("bengaluru|hyderabad", 570),
            Map.entry("hyderabad|bengaluru", 570),
            Map.entry("pune|hyderabad", 560),
            Map.entry("hyderabad|pune", 560),
            Map.entry("delhi|jaipur", 280),
            Map.entry("jaipur|delhi", 280),
            Map.entry("delhi|chandigarh", 245),
            Map.entry("chandigarh|delhi", 245),
            Map.entry("delhi|lucknow", 550),
            Map.entry("lucknow|delhi", 550),
            Map.entry("ahmedabad|surat", 265),
            Map.entry("surat|ahmedabad", 265),
            Map.entry("surat|mumbai", 285),
            Map.entry("mumbai|surat", 285),
            Map.entry("nagpur|hyderabad", 500),
            Map.entry("hyderabad|nagpur", 500),
            Map.entry("chennai|hyderabad", 625),
            Map.entry("hyderabad|chennai", 625),
            Map.entry("indore|pune", 590),
            Map.entry("pune|indore", 590),
            Map.entry("kochi|bengaluru", 545),
            Map.entry("bengaluru|kochi", 545),
            Map.entry("coimbatore|chennai", 505),
            Map.entry("chennai|coimbatore", 505)
    );

    private final LoadMatchRepository loadMatchRepository;
    private final TruckDetailsRepository truckDetailsRepository;
    private final NotificationService notificationService;
    private final int minMatchScore;

    public LoadMatchingService(
            LoadMatchRepository loadMatchRepository,
            TruckDetailsRepository truckDetailsRepository,
            NotificationService notificationService,
            @Value("${loadloop.matching.min-score:35}") int minMatchScore) {
        this.loadMatchRepository = loadMatchRepository;
        this.truckDetailsRepository = truckDetailsRepository;
        this.notificationService = notificationService;
        this.minMatchScore = minMatchScore;
    }

    /**
     * Computes estimated route distance between two normalized cities with a deterministic fallback.
     */
    public int estimateDistanceKm(String pickupLocation, String destination) {
        String normPickup = LocationNormalizer.normalize(pickupLocation);
        String normDest = LocationNormalizer.normalize(destination);
        if (normPickup.isBlank() || normDest.isBlank()) {
            return 250;
        }
        if (normPickup.equals(normDest)) {
            return 35;
        }
        Integer known = ROUTE_DISTANCE_KM.get(normPickup + "|" + normDest);
        if (known != null) {
            return known;
        }
        int hash = Math.abs((normPickup + "|" + normDest).hashCode());
        return 140 + (hash % 760);
    }

    /**
     * Generates and persists LoadMatch suggestions for all compatible available trucks
     * whenever a new load is posted or updated while AVAILABLE.
     */
    @Transactional
    public void generateMatchesForLoad(Load load) {
        if (load.getStatus() != LoadStatus.AVAILABLE) {
            return;
        }

        List<TruckDetails> availableTrucks = truckDetailsRepository.findAllAvailableWithOwner();
        for (TruckDetails truck : availableTrucks) {
            MatchEvaluation evaluation = evaluateMatch(load, truck);
            if (!evaluation.eligible() || evaluation.score() < minMatchScore) {
                continue;
            }

            LoadMatch match = loadMatchRepository
                    .findByLoadIdAndTruckOwnerId(load.getId(), truck.getOwner().getId())
                    .orElseGet(() -> {
                        LoadMatch m = new LoadMatch();
                        m.setLoad(load);
                        m.setTruckOwner(truck.getOwner());
                        return m;
                    });

            boolean isNewMatch = (match.getId() == null);
            match.setTruckDetails(truck);
            match.setMatchScore(evaluation.score());
            match.setMatchReason(evaluation.reason());
            if (match.getMatchStatus() == null || match.getMatchStatus() == MatchStatus.CANCELLED) {
                match.setMatchStatus(MatchStatus.SUGGESTED);
            }
            loadMatchRepository.save(match);

            if (isNewMatch && evaluation.score() >= 55) {
                notificationService.sendNotification(
                        truck.getOwner(),
                        load,
                        "High-Match Return Load (" + evaluation.score() + "%)",
                        String.format("%s -> %s (%sT, ₹%s) matches your %s.",
                                load.getPickupLocation(),
                                load.getDestination(),
                                load.getGoodsWeightTons().stripTrailingZeros().toPlainString(),
                                load.getExpectedPayment().toPlainString(),
                                truck.getVehicleType().getDisplayName()),
                        NotificationType.NEW_MATCH
                );
            }
        }
    }

    /**
     * Ranks available loads for a specific Truck Owner according to their truck profile.
     */
    @Transactional(readOnly = true)
    public List<LoadCardView> rankLoadsForTruckOwner(List<Load> availableLoads, TruckDetails truck) {
        List<LoadCardView> cards = new ArrayList<>();
        for (Load load : availableLoads) {
            if (truck == null) {
                cards.add(new LoadCardView(load, 50, "Complete your truck profile for tailored route scores", true));
            } else {
                MatchEvaluation eval = evaluateMatch(load, truck);
                cards.add(new LoadCardView(load, eval.score(), eval.reason(), eval.eligible()));
            }
        }
        cards.sort(Comparator
                .comparing(LoadCardView::eligible).reversed()
                .thenComparingInt(LoadCardView::matchScore).reversed()
                .thenComparing(c -> c.load().getPickupDate()));
        return cards;
    }

    /**
     * Scores compatibility between a load and a truck (0-100).
     */
    public MatchEvaluation evaluateMatch(Load load, TruckDetails truck) {
        if (load == null || truck == null) {
            return new MatchEvaluation(0, "Truck details unavailable", false);
        }

        boolean vehicleExact = truck.getVehicleType() == load.getRequiredVehicleType();
        boolean vehicleCompatible = truck.getVehicleType().isCompatibleWith(load.getRequiredVehicleType());
        boolean capacityOk = truck.getCapacityTons() != null
                && load.getGoodsWeightTons() != null
                && truck.getCapacityTons().compareTo(load.getGoodsWeightTons()) >= 0;

        if (!vehicleCompatible) {
            return new MatchEvaluation(12,
                    "Requires " + load.getRequiredVehicleType().getDisplayName(), false);
        }
        if (!capacityOk) {
            return new MatchEvaluation(20,
                    "Load weight (" + load.getGoodsWeightTons() + "T) exceeds truck capacity (" + truck.getCapacityTons() + "T)",
                    false);
        }

        int score = 0;
        List<String> reasons = new ArrayList<>();

        // 1. Vehicle type match (up to 40 pts)
        if (vehicleExact) {
            score += 40;
            reasons.add("Exact vehicle match");
        } else {
            score += 28;
            reasons.add("Compatible vehicle class");
        }

        // 2. Payload fit (15 pts)
        score += 15;

        // 3. Pickup location relevance (up to 25 pts)
        if (LocationNormalizer.isMatch(truck.getNormalizedCurrentLocation(), load.getNormalizedPickupLocation())) {
            score += 25;
            reasons.add("Pickup at current city");
        } else if (truck.getNormalizedCurrentLocation() != null && !truck.getNormalizedCurrentLocation().isBlank()) {
            score += 6;
        }

        // 4. Return destination alignment (up to 15 pts)
        if (truck.getNormalizedPreferredDestination() != null
                && !truck.getNormalizedPreferredDestination().isBlank()
                && LocationNormalizer.isMatch(truck.getNormalizedPreferredDestination(), load.getNormalizedDestination())) {
            score += 15;
            reasons.add("Matches return corridor");
        }

        // 5. Availability bonus (5 pts)
        if (truck.isAvailable()) {
            score += 5;
        }

        String summary = String.join(" • ", reasons);
        return new MatchEvaluation(Math.min(100, score), summary, true);
    }

    @Transactional
    public void markMatchAccepted(Load load, User truckOwner, TruckDetails truck) {
        List<LoadMatch> existing = loadMatchRepository.findByLoadId(load.getId());
        boolean winnerUpdated = false;
        LocalDateTime now = LocalDateTime.now();

        for (LoadMatch m : existing) {
            if (m.getTruckOwner().getId().equals(truckOwner.getId())) {
                m.setMatchStatus(MatchStatus.ACCEPTED);
                m.setAcceptedAt(now);
                winnerUpdated = true;
            } else if (m.getMatchStatus() == MatchStatus.SUGGESTED) {
                m.setMatchStatus(MatchStatus.SUPERSEDED);
            }
            loadMatchRepository.save(m);
        }

        if (!winnerUpdated) {
            MatchEvaluation eval = evaluateMatch(load, truck);
            LoadMatch winner = new LoadMatch();
            winner.setLoad(load);
            winner.setTruckOwner(truckOwner);
            winner.setTruckDetails(truck);
            winner.setMatchScore(Math.max(eval.score(), 60));
            winner.setMatchReason(eval.reason());
            winner.setMatchStatus(MatchStatus.ACCEPTED);
            winner.setAcceptedAt(now);
            loadMatchRepository.save(winner);
        }
    }

    @Transactional
    public void markMatchCompleted(Load load, User truckOwner) {
        if (truckOwner == null) {
            return;
        }
        loadMatchRepository.findByLoadIdAndTruckOwnerId(load.getId(), truckOwner.getId())
                .ifPresent(match -> {
                    match.setMatchStatus(MatchStatus.COMPLETED);
                    loadMatchRepository.save(match);
                });
    }

    public record MatchEvaluation(int score, String reason, boolean eligible) {
    }
}
