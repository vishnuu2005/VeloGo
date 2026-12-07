package com.velogo.repository;

import com.velogo.domain.RideReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RideReviewRepository extends JpaRepository<RideReview, String> {

    boolean existsByRideId(String rideId);

    List<RideReview> findByDriverIdOrderByCreatedAtDesc(String driverId);

    @Query("SELECT COALESCE(AVG(r.rating), 0.0) FROM RideReview r WHERE r.driverId = :driverId")
    Double findAverageRatingByDriverId(@Param("driverId") String driverId);

    long countByDriverId(String driverId);
}

