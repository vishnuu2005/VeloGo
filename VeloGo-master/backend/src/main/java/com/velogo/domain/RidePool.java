package com.velogo.domain;

import com.velogo.domain.enums.RidePoolStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "ride_pools", indexes = {
        @Index(name = "idx_ride_pools_status_dep", columnList = "status, departure_time")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RidePool {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "origin_area", nullable = false, length = 200)
    private String originArea;

    @Column(name = "destination_area", nullable = false, length = 200)
    private String destinationArea;

    @Column(name = "departure_time", nullable = false)
    private LocalDateTime departureTime;

    @Column(name = "max_seats", nullable = false)
    private Integer maxSeats;

    @Column(name = "available_seats", nullable = false)
    private Integer availableSeats;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private RidePoolStatus status = RidePoolStatus.OPEN;

    @PrePersist
    public void beforeInsert() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
        if (status == null) {
            status = RidePoolStatus.OPEN;
        }
    }
}
