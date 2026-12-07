package com.velogo.domain;

import com.velogo.domain.enums.LoyaltyTier;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "loyalty_accounts", indexes = {
        @Index(name = "idx_loyalty_accounts_user", columnList = "user_id", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoyaltyAccount {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "user_id", length = 36, nullable = false, unique = true)
    private String userId;

    @Column(nullable = false)
    @Builder.Default
    private Integer points = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    @Builder.Default
    private LoyaltyTier tier = LoyaltyTier.BRONZE;

    @PrePersist
    public void beforeInsert() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
        if (points == null) {
            points = 0;
        }
        if (tier == null) {
            tier = LoyaltyTier.BRONZE;
        }
    }
}
