package com.velogo.dto;

import com.velogo.domain.enums.LostItemStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class LostItemDtos {

    private LostItemDtos() {
    }

    public record CreateRequest(
            @Size(max = 36)
            String rideId,

            @NotBlank(message = "User ID is required")
            @Size(max = 36)
            String userId,

            @NotBlank(message = "Item description is required")
            @Size(max = 1000)
            String itemDescription
    ) {
    }

    public record UpdateStatusRequest(
            @NotNull(message = "Status is required")
            LostItemStatus status
    ) {
    }

    public record LostItemResponse(
            String id,
            String rideId,
            String userId,
            String itemDescription,
            LostItemStatus status,
            LocalDateTime createdAt
    ) {
    }
}

