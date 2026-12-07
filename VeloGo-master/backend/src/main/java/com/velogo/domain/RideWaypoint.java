package com.velogo.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "ride_waypoints", indexes = {
        @Index(name = "idx_ride_waypoints_booking_order", columnList = "booking_id, stop_order")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RideWaypoint {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "booking_id", length = 36, nullable = false)
    private String bookingId;

    @Column(name = "stop_order", nullable = false)
    private Integer stopOrder;

    @Column(nullable = false, length = 500)
    private String address;

    @Column(name = "leg_distance_km", precision = 8, scale = 2)
    private BigDecimal legDistanceKm;

    @PrePersist
    public void beforeInsert() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }
}

