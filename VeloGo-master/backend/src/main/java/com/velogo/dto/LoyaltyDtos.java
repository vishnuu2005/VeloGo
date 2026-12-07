package com.velogo.dto;

import com.velogo.domain.enums.LoyaltyTier;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public final class LoyaltyDtos {

    private LoyaltyDtos() {
    }

    public record EarnRequest(
            @NotNull @Min(1)
            Integer points,
            String rideId
    ) {
    }

    public record RedeemRequest(
            @NotNull @Min(10)
            Integer points
    ) {
    }

    public record LoyaltyAccountResponse(
            String id,
            String userId,
            Integer points,
            LoyaltyTier tier
    ) {
    }

    public record RedeemResponse(
            String voucherCode,
            Integer pointsRedeemed,
            BigDecimal discountAmount,
            Integer remainingPoints,
            LoyaltyTier tier
    ) {
    }
}
