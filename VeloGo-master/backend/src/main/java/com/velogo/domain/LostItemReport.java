package com.velogo.domain;

import com.velogo.domain.enums.LostItemStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "lost_item_reports", indexes = {
        @Index(name = "idx_lost_item_reports_user", columnList = "user_id, created_at"),
        @Index(name = "idx_lost_item_reports_ride", columnList = "ride_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LostItemReport {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "ride_id", length = 36)
    private String rideId;

    @Column(name = "user_id", length = 36, nullable = false)
    private String userId;

    @Column(name = "item_description", nullable = false, length = 1000)
    private String itemDescription;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private LostItemStatus status = LostItemStatus.REPORTED;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void beforeInsert() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
        if (status == null) {
            status = LostItemStatus.REPORTED;
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}

