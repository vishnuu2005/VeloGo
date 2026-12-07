package com.velogo.dto;

import com.velogo.domain.enums.ScheduledRideStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class ScheduledRideDtos {

    private ScheduledRideDtos() {
    }

    public record CreateRequest(
            @NotBlank(message = "User ID is required")
            @Size(max = 36)
            String userId,

            @NotBlank(message = "Pickup location is required")
            @Size(max = 500)
            String pickupLocation,

            @NotBlank(message = "Drop location is required")
            @Size(max = 500)
            String dropLocation,

            @NotNull(message = "Scheduled time is required")
            LocalDateTime scheduledTime
    ) {
    }

    public record UpdateRequest(
            @Size(max = 500)
            String pickupLocation,

            @Size(max = 500)
            String dropLocation,

            LocalDateTime scheduledTime
    ) {
    }

    public record ScheduledRideResponse(
            String id,
            String userId,
            String pickupLocation,
            String dropLocation,
            LocalDateTime scheduledTime,
            ScheduledRideStatus status,
            LocalDateTime createdAt
    ) {
    }
}

