package com.velogo.repository;

import com.velogo.domain.ScheduledRide;
import com.velogo.domain.enums.ScheduledRideStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ScheduledRideRepository extends JpaRepository<ScheduledRide, String> {

    List<ScheduledRide> findByUserIdOrderByScheduledTimeAsc(String userId);

    List<ScheduledRide> findByUserIdAndStatusOrderByScheduledTimeAsc(String userId, ScheduledRideStatus status);

    Optional<ScheduledRide> findByIdAndUserId(String id, String userId);

    boolean existsByUserIdAndStatusAndScheduledTimeBetween(
            String userId,
            ScheduledRideStatus status,
            LocalDateTime windowStart,
            LocalDateTime windowEnd
    );

    boolean existsByUserIdAndStatusAndScheduledTimeBetweenAndIdNot(
            String userId,
            ScheduledRideStatus status,
            LocalDateTime windowStart,
            LocalDateTime windowEnd,
            String id
    );

    @Query("SELECT COUNT(s) > 0 FROM ScheduledRide s WHERE s.userId = :userId " +
            "AND s.status = com.velogo.domain.enums.ScheduledRideStatus.SCHEDULED " +
            "AND s.scheduledTime BETWEEN :windowStart AND :windowEnd")
    boolean existsOverlappingSlot(
            @Param("userId") String userId,
            @Param("windowStart") LocalDateTime windowStart,
            @Param("windowEnd") LocalDateTime windowEnd
    );
}

