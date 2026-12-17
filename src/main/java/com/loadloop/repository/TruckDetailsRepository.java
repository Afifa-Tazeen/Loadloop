package com.loadloop.repository;

import com.loadloop.entity.TruckDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TruckDetailsRepository extends JpaRepository<TruckDetails, Long> {

    Optional<TruckDetails> findByOwnerId(Long ownerId);

    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);

    boolean existsByRegistrationNumberIgnoreCaseAndOwnerIdNot(String registrationNumber, Long ownerId);

    @Query("SELECT t FROM TruckDetails t JOIN FETCH t.owner WHERE t.available = true AND t.owner.active = true")
    List<TruckDetails> findAllAvailableWithOwner();

    long countByAvailableTrue();
}
