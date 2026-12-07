package com.velogo.dto;

import com.velogo.domain.enums.RidePoolStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class RidePoolDtos {

    private RidePoolDtos() {
    }

    public record CreatePoolRequest(
            @NotBlank(message = "Origin area is required")
            @Size(max = 200)
            String originArea,

            @NotBlank(message = "Destination area is required")
            @Size(max = 200)
            String destinationArea,

            @NotNull(message = "Departure time is required")
            LocalDateTime departureTime,

            @NotNull(message = "Max seats is required")
            @Min(1)
            @Max(6)
            Integer maxSeats
    ) {
    }

    public record RidePoolResponse(
            String id,
            String originArea,
            String destinationArea,
            LocalDateTime departureTime,
            Integer maxSeats,
            Integer availableSeats,
            RidePoolStatus status
    ) {
    }
}
