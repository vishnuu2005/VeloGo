package com.velogo.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "ride_reviews", indexes = {
        @Index(name = "idx_ride_reviews_ride", columnList = "ride_id", unique = true),
        @Index(name = "idx_ride_reviews_driver", columnList = "driver_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RideReview {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "ride_id", length = 36, nullable = false, unique = true)
    private String rideId;

    @Column(name = "driver_id", length = 36, nullable = false)
    private String driverId;

    @Column(name = "rider_id", length = 36, nullable = false)
    private String riderId;

    @Column(nullable = false)
    private Integer rating;

    @Column(length = 300)
    private String tags;

    @Column(length = 1000)
    private String comment;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void beforeInsert() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}

