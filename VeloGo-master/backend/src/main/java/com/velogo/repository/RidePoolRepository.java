package com.velogo.repository;

import com.velogo.domain.RidePool;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RidePoolRepository extends JpaRepository<RidePool, String> {

    @Query("SELECT p FROM RidePool p WHERE p.status = com.velogo.domain.enums.RidePoolStatus.OPEN " +
            "AND (:origin IS NULL OR LOWER(p.originArea) LIKE LOWER(CONCAT('%', :origin, '%'))) " +
            "AND (:destination IS NULL OR LOWER(p.destinationArea) LIKE LOWER(CONCAT('%', :destination, '%'))) " +
            "ORDER BY p.departureTime ASC")
    List<RidePool> findOpenPools(
            @Param("origin") String origin,
            @Param("destination") String destination
    );
}
