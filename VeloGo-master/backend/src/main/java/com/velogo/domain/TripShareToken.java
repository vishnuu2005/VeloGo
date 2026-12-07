package com.velogo.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "trip_share_tokens", indexes = {
        @Index(name = "idx_trip_share_tokens_token", columnList = "token", unique = true),
        @Index(name = "idx_trip_share_tokens_ride", columnList = "ride_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TripShareToken {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "ride_id", length = 36, nullable = false)
    private String rideId;

    @Column(nullable = false, unique = true, length = 64)
    private String token;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @PrePersist
    public void beforeInsert() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
        if (token == null) {
            token = UUID.randomUUID().toString();
        }
    }
}

