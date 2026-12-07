package com.velogo.dto;

import com.velogo.domain.enums.WalletTransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class WalletDtos {

    private WalletDtos() {
    }

    public record AmountRequest(
            @NotNull(message = "Amount is required")
            @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
            BigDecimal amount,

            @Size(max = 200)
            String reference
    ) {
    }

    public record WalletResponse(
            String id,
            String userId,
            BigDecimal balance,
            LocalDateTime updatedAt
    ) {
    }

    public record WalletTransactionResponse(
            String id,
            String walletId,
            WalletTransactionType type,
            BigDecimal amount,
            String reference,
            LocalDateTime createdAt
    ) {
    }
}
