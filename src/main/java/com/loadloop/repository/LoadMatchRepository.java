package com.loadloop.repository;

import com.loadloop.entity.LoadMatch;
import com.loadloop.entity.MatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LoadMatchRepository extends JpaRepository<LoadMatch, Long> {

    Optional<LoadMatch> findByLoadIdAndTruckOwnerId(Long loadId, Long truckOwnerId);

    List<LoadMatch> findByLoadId(Long loadId);

    @Query("""
            SELECT lm FROM LoadMatch lm
            JOIN FETCH lm.load l
            JOIN FETCH l.businessOwner
            WHERE lm.truckOwner.id = :ownerId
              AND lm.matchStatus = :status
              AND l.status = com.loadloop.entity.LoadStatus.AVAILABLE
            ORDER BY lm.matchScore DESC, l.pickupDate ASC
            """)
    List<LoadMatch> findSuggestedMatchesForOwner(@Param("ownerId") Long ownerId, @Param("status") MatchStatus status);

    void deleteByLoadId(Long loadId);
}
