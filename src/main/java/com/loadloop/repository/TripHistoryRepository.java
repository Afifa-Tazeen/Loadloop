package com.loadloop.repository;

import com.loadloop.entity.TripHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TripHistoryRepository extends JpaRepository<TripHistory, Long> {

    @Query("""
            SELECT th FROM TripHistory th
            JOIN FETCH th.updatedBy
            WHERE th.load.id = :loadId
            ORDER BY th.createdAt DESC
            """)
    List<TripHistory> findByLoadIdOrderByCreatedAtDesc(@Param("loadId") Long loadId);

    @Query("""
            SELECT th FROM TripHistory th
            JOIN FETCH th.load l
            JOIN FETCH th.updatedBy
            WHERE l.businessOwner.id = :businessOwnerId
            ORDER BY th.createdAt DESC
            """)
    List<TripHistory> findRecentByBusinessOwner(@Param("businessOwnerId") Long businessOwnerId);

    void deleteByLoadId(Long loadId);
}
