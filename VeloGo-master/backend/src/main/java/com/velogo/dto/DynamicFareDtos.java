package com.velogo.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class DynamicFareDtos {

    private DynamicFareDtos() {
    }

    public record WaypointInput(
            @NotBlank String address,
            BigDecimal legDistanceKm
    ) {
    }

    public record FareEstimateRequest(
            @NotBlank(message = "Pickup location is required")
            String pickup,

            @NotBlank(message = "Drop location is required")
            String drop,

            List<WaypointInput> waypoints,

            LocalDateTime timestamp
    ) {
    }

    public record FareEstimateResponse(
            BigDecimal baseFare,
            BigDecimal distanceFare,
            BigDecimal timeFare,
            BigDecimal surgeMultiplier,
            BigDecimal totalFare,
            BigDecimal estimatedDistanceKm,
            int estimatedDurationMinutes,
            String peakWindowLabel
    ) {
    }
}

