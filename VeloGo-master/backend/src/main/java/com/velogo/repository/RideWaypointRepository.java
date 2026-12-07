package com.velogo.repository;

import com.velogo.domain.RideWaypoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RideWaypointRepository extends JpaRepository<RideWaypoint, String> {

    List<RideWaypoint> findByBookingIdOrderByStopOrderAsc(String bookingId);
}

