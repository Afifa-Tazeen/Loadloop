package com.loadloop.repository;

import com.loadloop.entity.Load;
import com.loadloop.entity.LoadStatus;
import com.loadloop.entity.VehicleType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LoadRepository extends JpaRepository<Load, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM Load l WHERE l.id = :id")
    Optional<Load> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT l FROM Load l
            JOIN FETCH l.businessOwner
            LEFT JOIN FETCH l.assignedTruckOwner
            WHERE l.id = :id
            """)
    Optional<Load> findByIdWithUsers(@Param("id") Long id);

    @Query("""
            SELECT l FROM Load l
            JOIN FETCH l.businessOwner
            WHERE l.status = com.loadloop.entity.LoadStatus.AVAILABLE
              AND (:pickup IS NULL OR :pickup = '' OR l.normalizedPickupLocation LIKE CONCAT('%', :pickup, '%'))
              AND (:destination IS NULL OR :destination = '' OR l.normalizedDestination LIKE CONCAT('%', :destination, '%'))
              AND (:vehicleType IS NULL OR l.requiredVehicleType = :vehicleType)
            ORDER BY l.pickupDate ASC, l.createdAt DESC
            """)
    List<Load> searchAvailableLoads(
            @Param("pickup") String normalizedPickup,
            @Param("destination") String normalizedDestination,
            @Param("vehicleType") VehicleType vehicleType);

    List<Load> findTop6ByStatusOrderByCreatedAtDesc(LoadStatus status);

    @Query("""
            SELECT l FROM Load l
            JOIN FETCH l.businessOwner
            LEFT JOIN FETCH l.assignedTruckOwner
            WHERE l.businessOwner.id = :businessOwnerId
            ORDER BY l.createdAt DESC
            """)
    List<Load> findByBusinessOwnerIdOrderByCreatedAtDesc(@Param("businessOwnerId") Long businessOwnerId);

    @Query("""
            SELECT l FROM Load l
            JOIN FETCH l.businessOwner
            LEFT JOIN FETCH l.assignedTruckOwner
            WHERE l.assignedTruckOwner.id = :truckOwnerId
              AND l.status IN :statuses
            ORDER BY l.updatedAt DESC
            """)
    List<Load> findByAssignedTruckOwnerAndStatuses(
            @Param("truckOwnerId") Long truckOwnerId,
            @Param("statuses") Collection<LoadStatus> statuses);

    long countByStatus(LoadStatus status);

    long countByStatusIn(Collection<LoadStatus> statuses);

    long countByBusinessOwnerId(Long businessOwnerId);

    long countByBusinessOwnerIdAndStatus(Long businessOwnerId, LoadStatus status);

    long countByBusinessOwnerIdAndStatusIn(Long businessOwnerId, Collection<LoadStatus> statuses);

    long countByAssignedTruckOwnerIdAndStatus(Long truckOwnerId, LoadStatus status);

    long countByAssignedTruckOwnerIdAndStatusIn(Long truckOwnerId, Collection<LoadStatus> statuses);

    @Query("SELECT COALESCE(SUM(l.expectedPayment), 0) FROM Load l WHERE l.assignedTruckOwner.id = :ownerId AND l.status = com.loadloop.entity.LoadStatus.DELIVERED")
    BigDecimal sumDeliveredEarningsByTruckOwner(@Param("ownerId") Long ownerId);

    @Query("SELECT COALESCE(SUM(l.estimatedFuelSavedLiters), 0) FROM Load l WHERE l.assignedTruckOwner.id = :ownerId AND l.status IN :statuses")
    BigDecimal sumFuelSavedByTruckOwner(@Param("ownerId") Long ownerId, @Param("statuses") Collection<LoadStatus> statuses);

    @Query("SELECT COALESCE(SUM(l.estimatedFuelSavedLiters), 0) FROM Load l WHERE l.status IN :statuses")
    BigDecimal sumTotalFuelSaved(@Param("statuses") Collection<LoadStatus> statuses);

    @Query("SELECT COALESCE(SUM(l.estimatedCo2SavedKg), 0) FROM Load l WHERE l.status IN :statuses")
    BigDecimal sumTotalCo2Saved(@Param("statuses") Collection<LoadStatus> statuses);
}
