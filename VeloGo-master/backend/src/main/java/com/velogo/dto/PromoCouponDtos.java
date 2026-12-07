package com.velogo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class PromoCouponDtos {

    private PromoCouponDtos() {
    }

    public record ValidateRequest(
            @NotBlank(message = "Coupon code is required")
            @Size(max = 40)
            String code,

            @NotNull(message = "Fare amount is required")
            @DecimalMin(value = "0.0", inclusive = true)
            BigDecimal fareAmount
    ) {
    }

    public record ValidateResponse(
            boolean valid,
            String code,
            BigDecimal discountAmount,
            BigDecimal finalFare,
            String message
    ) {
    }

    public record CreateRequest(
            @NotBlank(message = "Coupon code is required")
            @Size(max = 40)
            String code,

            @NotNull @DecimalMin("0.01")
            BigDecimal discountPercent,

            @NotNull @DecimalMin("0.00")
            BigDecimal maxDiscount,

            @NotNull @DecimalMin("0.00")
            BigDecimal minFare,

            @NotNull
            LocalDateTime expiresAt,

            @NotNull @Min(1)
            Integer usageLimit
    ) {
    }

    public record PromoCouponResponse(
            String id,
            String code,
            BigDecimal discountPercent,
            BigDecimal maxDiscount,
            BigDecimal minFare,
            LocalDateTime expiresAt,
            Integer usageLimit,
            Integer usedCount
    ) {
    }
}

