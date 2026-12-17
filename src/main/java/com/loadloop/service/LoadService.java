package com.loadloop.service;

import com.loadloop.dto.LoadFormDto;
import com.loadloop.dto.PlatformStatsDto;
import com.loadloop.entity.*;
import com.loadloop.exception.BusinessRuleException;
import com.loadloop.exception.ResourceNotFoundException;
import com.loadloop.exception.UnauthorizedActionException;
import com.loadloop.repository.*;
import com.loadloop.util.LocationNormalizer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Core service for load CRUD, marketplace filtering, atomic load acceptance,
 * trip status progression, and live platform/dashboard analytics.
 */
@Service
public class LoadService {

    private static final List<LoadStatus> ACTIVE_TRIP_STATUSES = List.of(
            LoadStatus.ACCEPTED, LoadStatus.PICKED_UP, LoadStatus.IN_TRANSIT);

    private static final List<LoadStatus> MATCHED_OR_COMPLETED_STATUSES = List.of(
            LoadStatus.ACCEPTED, LoadStatus.PICKED_UP, LoadStatus.IN_TRANSIT, LoadStatus.DELIVERED);

    private final LoadRepository loadRepository;
    private final UserRepository userRepository;
    private final TruckDetailsRepository truckDetailsRepository;
    private final LoadMatchRepository loadMatchRepository;
    private final TripHistoryRepository tripHistoryRepository;
    private final NotificationRepository notificationRepository;
    private final LoadMatchingService loadMatchingService;
    private final NotificationService notificationService;

    public LoadService(
            LoadRepository loadRepository,
            UserRepository userRepository,
            TruckDetailsRepository truckDetailsRepository,
            LoadMatchRepository loadMatchRepository,
            TripHistoryRepository tripHistoryRepository,
            NotificationRepository notificationRepository,
            LoadMatchingService loadMatchingService,
            NotificationService notificationService) {
        this.loadRepository = loadRepository;
        this.userRepository = userRepository;
        this.truckDetailsRepository = truckDetailsRepository;
        this.loadMatchRepository = loadMatchRepository;
        this.tripHistoryRepository = tripHistoryRepository;
        this.notificationRepository = notificationRepository;
        this.loadMatchingService = loadMatchingService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public PlatformStatsDto getPlatformStats() {
        long availableTrucks = truckDetailsRepository.countByAvailableTrue();
        long activeLoads = loadRepository.countByStatus(LoadStatus.AVAILABLE);
        long successfulMatches = loadRepository.countByStatusIn(MATCHED_OR_COMPLETED_STATUSES);
        BigDecimal fuelSaved = loadRepository.sumTotalFuelSaved(MATCHED_OR_COMPLETED_STATUSES);
        BigDecimal co2Saved = loadRepository.sumTotalCo2Saved(MATCHED_OR_COMPLETED_STATUSES);
        return new PlatformStatsDto(
                availableTrucks,
                activeLoads,
                successfulMatches,
                fuelSaved != null ? fuelSaved : BigDecimal.ZERO,
                co2Saved != null ? co2Saved : BigDecimal.ZERO
        );
    }

    @Transactional(readOnly = true)
    public List<Load> getFeaturedAvailableLoads() {
        return loadRepository.findTop6ByStatusOrderByCreatedAtDesc(LoadStatus.AVAILABLE);
    }

    @Transactional(readOnly = true)
    public List<Load> searchAvailableLoads(String pickup, String destination, VehicleType vehicleType) {
        String normPickup = LocationNormalizer.normalize(pickup);
        String normDest = LocationNormalizer.normalize(destination);
        return loadRepository.searchAvailableLoads(normPickup, normDest, vehicleType);
    }

    @Transactional(readOnly = true)
    public Load getLoadDetails(Long loadId) {
        return loadRepository.findByIdWithUsers(loadId)
                .orElseThrow(() -> new ResourceNotFoundException("Load #" + loadId + " was not found."));
    }

    @Transactional(readOnly = true)
    public List<TripHistory> getTripHistory(Long loadId) {
        return tripHistoryRepository.findByLoadIdOrderByCreatedAtDesc(loadId);
    }

    @Transactional
    public Load createLoad(Long businessOwnerId, LoadFormDto dto) {
        User businessOwner = userRepository.findById(businessOwnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Business account not found."));
        if (businessOwner.getRole() != Role.BUSINESS_OWNER) {
            throw new UnauthorizedActionException("Only Business Owners can post new loads.");
        }

        Load load = new Load();
        load.setBusinessOwner(businessOwner);
        applyFormToLoad(load, dto);
        load.setStatus(LoadStatus.AVAILABLE);

        Load saved = loadRepository.save(load);
        recordHistory(saved, null, null, LoadStatus.AVAILABLE,
                saved.getPickupLocation(), "Load posted to LoadLoop marketplace.", businessOwner);

        loadMatchingService.generateMatchesForLoad(saved);
        return saved;
    }

    @Transactional
    public Load updateLoad(Long loadId, Long businessOwnerId, LoadFormDto dto) {
        Load load = loadRepository.findByIdWithUsers(loadId)
                .orElseThrow(() -> new ResourceNotFoundException("Load #" + loadId + " not found."));
        verifyBusinessOwnerOwnership(load, businessOwnerId);

        if (load.getStatus() != LoadStatus.AVAILABLE) {
            throw new BusinessRuleException("Only AVAILABLE loads can be edited. This load is currently " + load.getStatus().getDisplayName() + ".");
        }

        applyFormToLoad(load, dto);
        Load updated = loadRepository.save(load);
        loadMatchingService.generateMatchesForLoad(updated);
        return updated;
    }

    @Transactional
    public void deleteLoad(Long loadId, Long businessOwnerId) {
        Load load = loadRepository.findByIdWithUsers(loadId)
                .orElseThrow(() -> new ResourceNotFoundException("Load #" + loadId + " not found."));
        verifyBusinessOwnerOwnership(load, businessOwnerId);

        if (load.getStatus() != LoadStatus.AVAILABLE && load.getStatus() != LoadStatus.CANCELLED) {
            throw new BusinessRuleException("Cannot delete a load that has already been accepted or is in transit.");
        }

        notificationRepository.detachLoad(loadId);
        loadMatchRepository.deleteByLoadId(loadId);
        tripHistoryRepository.deleteByLoadId(loadId);
        loadRepository.delete(load);
    }

    @Transactional
    public void cancelLoad(Long loadId, Long businessOwnerId) {
        Load load = loadRepository.findByIdForUpdate(loadId)
                .orElseThrow(() -> new ResourceNotFoundException("Load #" + loadId + " not found."));
        verifyBusinessOwnerOwnership(load, businessOwnerId);

        if (!load.getStatus().canTransitionTo(LoadStatus.CANCELLED)) {
            throw new BusinessRuleException("Load #" + loadId + " cannot be cancelled in its current state (" + load.getStatus().getDisplayName() + ").");
        }

        LoadStatus previous = load.getStatus();
        User assignedTruckOwner = load.getAssignedTruckOwner();
        load.setStatus(LoadStatus.CANCELLED);
        loadRepository.save(load);

        recordHistory(load, assignedTruckOwner, previous, LoadStatus.CANCELLED,
                load.getPickupLocation(), "Cancelled by business owner.", load.getBusinessOwner());

        if (assignedTruckOwner != null) {
            truckDetailsRepository.findByOwnerId(assignedTruckOwner.getId()).ifPresent(truck -> {
                truck.setAvailable(true);
                truckDetailsRepository.save(truck);
            });
            notificationService.sendNotification(
                    assignedTruckOwner,
                    load,
                    "Load #" + load.getId() + " Cancelled",
                    load.getBusinessOwner().getCompanyName() + " cancelled the load from "
                            + load.getPickupLocation() + " to " + load.getDestination() + ".",
                    NotificationType.STATUS_UPDATE
            );
        }
    }

    /**
     * Atomically accepts a load for a Truck Owner using a pessimistic database lock
     * plus JPA optimistic versioning to eliminate race-condition duplicate acceptances.
     */
    @Transactional
    public Load acceptLoad(Long loadId, Long truckOwnerId) {
        Load load = loadRepository.findByIdForUpdate(loadId)
                .orElseThrow(() -> new ResourceNotFoundException("Load #" + loadId + " not found."));

        if (load.getStatus() != LoadStatus.AVAILABLE || load.getAssignedTruckOwner() != null) {
            throw new BusinessRuleException("This load has already been accepted by another truck owner.");
        }

        User truckOwner = userRepository.findById(truckOwnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Truck owner account not found."));
        if (truckOwner.getRole() != Role.TRUCK_OWNER) {
            throw new UnauthorizedActionException("Only Truck Owners can accept loads.");
        }

        TruckDetails truck = truckDetailsRepository.findByOwnerId(truckOwnerId)
                .orElseThrow(() -> new BusinessRuleException("Please complete your truck profile before accepting loads."));

        if (!truck.getVehicleType().isCompatibleWith(load.getRequiredVehicleType())) {
            throw new BusinessRuleException("Your vehicle (" + truck.getVehicleType().getDisplayName()
                    + ") is not compatible with required type (" + load.getRequiredVehicleType().getDisplayName() + ").");
        }
        if (truck.getCapacityTons().compareTo(load.getGoodsWeightTons()) < 0) {
            throw new BusinessRuleException("Load weight (" + load.getGoodsWeightTons()
                    + "T) exceeds your truck capacity (" + truck.getCapacityTons() + "T).");
        }

        load.setStatus(LoadStatus.ACCEPTED);
        load.setAssignedTruckOwner(truckOwner);
        Load saved = loadRepository.save(load);

        truck.setAvailable(false);
        truckDetailsRepository.save(truck);

        loadMatchingService.markMatchAccepted(saved, truckOwner, truck);
        recordHistory(saved, truckOwner, LoadStatus.AVAILABLE, LoadStatus.ACCEPTED,
                truck.getCurrentLocation(),
                "Accepted by " + truckOwner.getFullName() + " (" + truck.getRegistrationNumber() + ").",
                truckOwner);

        notificationService.sendNotification(
                saved.getBusinessOwner(),
                saved,
                "Truck Matched for Load #" + saved.getId(),
                truckOwner.getFullName() + " (" + truck.getRegistrationNumber() + " - "
                        + truck.getVehicleType().getDisplayName() + ") accepted your load from "
                        + saved.getPickupLocation() + " to " + saved.getDestination() + ".",
                NotificationType.LOAD_ACCEPTED
        );

        notificationService.sendNotification(
                truckOwner,
                saved,
                "Load #" + saved.getId() + " Confirmed",
                "You are assigned to haul " + saved.getTitle() + " from "
                        + saved.getPickupLocation() + " to " + saved.getDestination() + ".",
                NotificationType.LOAD_ACCEPTED
        );

        return saved;
    }

    /**
     * Advances trip status (ACCEPTED -> PICKED_UP -> IN_TRANSIT -> DELIVERED) for the assigned Truck Owner.
     */
    @Transactional
    public Load updateTripStatus(Long loadId, Long truckOwnerId, LoadStatus targetStatus, String locationNote, String remarks) {
        Load load = loadRepository.findByIdForUpdate(loadId)
                .orElseThrow(() -> new ResourceNotFoundException("Load #" + loadId + " not found."));

        if (load.getAssignedTruckOwner() == null || !load.getAssignedTruckOwner().getId().equals(truckOwnerId)) {
            throw new UnauthorizedActionException("Only the assigned truck owner can update this trip's status.");
        }

        LoadStatus previous = load.getStatus();
        if (!previous.canTransitionTo(targetStatus) || targetStatus == LoadStatus.CANCELLED) {
            throw new BusinessRuleException("Invalid status transition from "
                    + previous.getDisplayName() + " to " + targetStatus.getDisplayName() + ".");
        }

        User truckOwner = load.getAssignedTruckOwner();
        load.setStatus(targetStatus);
        Load saved = loadRepository.save(load);

        if (targetStatus == LoadStatus.DELIVERED) {
            truckDetailsRepository.findByOwnerId(truckOwnerId).ifPresent(truck -> {
                truck.setAvailable(true);
                truck.setCurrentLocation(saved.getDestination());
                truckDetailsRepository.save(truck);
            });
            loadMatchingService.markMatchCompleted(saved, truckOwner);
        }

        String resolvedLocation = (locationNote != null && !locationNote.isBlank())
                ? locationNote.trim()
                : (targetStatus == LoadStatus.DELIVERED ? saved.getDestination() : saved.getPickupLocation());

        String resolvedRemarks = (remarks != null && !remarks.isBlank())
                ? remarks.trim()
                : "Status updated to " + targetStatus.getDisplayName() + ".";

        recordHistory(saved, truckOwner, previous, targetStatus, resolvedLocation, resolvedRemarks, truckOwner);

        NotificationType notifType = targetStatus == LoadStatus.DELIVERED
                ? NotificationType.DELIVERY_COMPLETED
                : NotificationType.STATUS_UPDATE;

        String notifTitle = targetStatus == LoadStatus.DELIVERED
                ? "Load #" + saved.getId() + " Delivered!"
                : "Trip Update: " + targetStatus.getDisplayName();

        notificationService.sendNotification(
                saved.getBusinessOwner(),
                saved,
                notifTitle,
                "Load #" + saved.getId() + " (" + saved.getPickupLocation() + " -> " + saved.getDestination()
                        + ") is now " + targetStatus.getDisplayName() + " at " + resolvedLocation + ".",
                notifType
        );

        return saved;
    }

    @Transactional(readOnly = true)
    public List<Load> getLoadsForBusinessOwner(Long businessOwnerId) {
        return loadRepository.findByBusinessOwnerIdOrderByCreatedAtDesc(businessOwnerId);
    }

    @Transactional(readOnly = true)
    public List<Load> getActiveTripsForTruckOwner(Long truckOwnerId) {
        return loadRepository.findByAssignedTruckOwnerAndStatuses(truckOwnerId, ACTIVE_TRIP_STATUSES);
    }

    @Transactional(readOnly = true)
    public List<Load> getCompletedTripsForTruckOwner(Long truckOwnerId) {
        return loadRepository.findByAssignedTruckOwnerAndStatuses(truckOwnerId, List.of(LoadStatus.DELIVERED));
    }

    @Transactional(readOnly = true)
    public List<TripHistory> getRecentBusinessActivity(Long businessOwnerId) {
        List<TripHistory> all = tripHistoryRepository.findRecentByBusinessOwner(businessOwnerId);
        return all.size() > 10 ? all.subList(0, 10) : all;
    }

    @Transactional(readOnly = true)
    public TruckOwnerStats getTruckOwnerStats(Long truckOwnerId) {
        long completedTrips = loadRepository.countByAssignedTruckOwnerIdAndStatus(truckOwnerId, LoadStatus.DELIVERED);
        long acceptedLoads = loadRepository.countByAssignedTruckOwnerIdAndStatusIn(truckOwnerId, ACTIVE_TRIP_STATUSES);
        long availableLoads = loadRepository.countByStatus(LoadStatus.AVAILABLE);
        BigDecimal totalEarnings = loadRepository.sumDeliveredEarningsByTruckOwner(truckOwnerId);
        BigDecimal fuelSaved = loadRepository.sumFuelSavedByTruckOwner(truckOwnerId, MATCHED_OR_COMPLETED_STATUSES);
        return new TruckOwnerStats(
                completedTrips,
                availableLoads,
                acceptedLoads,
                totalEarnings != null ? totalEarnings : BigDecimal.ZERO,
                fuelSaved != null ? fuelSaved : BigDecimal.ZERO
        );
    }

    @Transactional(readOnly = true)
    public BusinessOwnerStats getBusinessOwnerStats(Long businessOwnerId) {
        long totalPosted = loadRepository.countByBusinessOwnerId(businessOwnerId);
        long activeRequests = loadRepository.countByBusinessOwnerIdAndStatus(businessOwnerId, LoadStatus.AVAILABLE);
        long matchedTrucks = loadRepository.countByBusinessOwnerIdAndStatusIn(businessOwnerId, ACTIVE_TRIP_STATUSES);
        long completedDeliveries = loadRepository.countByBusinessOwnerIdAndStatus(businessOwnerId, LoadStatus.DELIVERED);
        return new BusinessOwnerStats(totalPosted, activeRequests, matchedTrucks, completedDeliveries);
    }

    @Transactional(readOnly = true)
    public LoadFormDto toFormDto(Load load) {
        LoadFormDto dto = new LoadFormDto();
        dto.setId(load.getId());
        dto.setTitle(load.getTitle());
        dto.setPickupLocation(load.getPickupLocation());
        dto.setDestination(load.getDestination());
        dto.setDistanceKm(load.getDistanceKm());
        dto.setGoodsDescription(load.getGoodsDescription());
        dto.setGoodsWeightTons(load.getGoodsWeightTons());
        dto.setRequiredVehicleType(load.getRequiredVehicleType());
        dto.setExpectedPayment(load.getExpectedPayment());
        dto.setPickupDate(load.getPickupDate());
        dto.setAdditionalInstructions(load.getAdditionalInstructions());
        return dto;
    }

    private void applyFormToLoad(Load load, LoadFormDto dto) {
        load.setPickupLocation(dto.getPickupLocation().trim());
        load.setDestination(dto.getDestination().trim());
        BigDecimal distance = dto.getDistanceKm() != null
                ? dto.getDistanceKm()
                : BigDecimal.valueOf(loadMatchingService.estimateDistanceKm(dto.getPickupLocation(), dto.getDestination()));
        load.setDistanceKm(distance);
        load.setGoodsDescription(dto.getGoodsDescription().trim());
        if (dto.getTitle() != null && !dto.getTitle().isBlank()) {
            load.setTitle(dto.getTitle().trim());
        } else {
            String desc = dto.getGoodsDescription().trim();
            load.setTitle(desc.length() > 75 ? desc.substring(0, 72) + "..." : desc);
        }
        load.setGoodsWeightTons(dto.getGoodsWeightTons());
        load.setRequiredVehicleType(dto.getRequiredVehicleType());
        load.setExpectedPayment(dto.getExpectedPayment());
        load.setPickupDate(dto.getPickupDate());
        load.setAdditionalInstructions(dto.getAdditionalInstructions() != null
                ? dto.getAdditionalInstructions().trim()
                : null);
        load.syncDerivedFields();
    }

    private void verifyBusinessOwnerOwnership(Load load, Long businessOwnerId) {
        if (!load.getBusinessOwner().getId().equals(businessOwnerId)) {
            throw new UnauthorizedActionException("You are not authorized to modify Load #" + load.getId() + ".");
        }
    }

    private void recordHistory(
            Load load,
            User truckOwner,
            LoadStatus previousStatus,
            LoadStatus newStatus,
            String locationNote,
            String remarks,
            User updatedBy) {
        TripHistory history = new TripHistory();
        history.setLoad(load);
        history.setTruckOwner(truckOwner);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(newStatus);
        history.setLocationNote(locationNote);
        history.setRemarks(remarks);
        history.setUpdatedBy(updatedBy);
        tripHistoryRepository.save(history);
    }

    public record TruckOwnerStats(
            long completedTrips,
            long availableLoads,
            long acceptedLoads,
            BigDecimal totalEarnings,
            BigDecimal fuelSavedLiters
    ) {
    }

    public record BusinessOwnerStats(
            long totalPosted,
            long activeRequests,
            long matchedTrucks,
            long completedDeliveries
    ) {
    }
}
