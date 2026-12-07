package com.velogo.dto;

import com.velogo.domain.enums.RideStatus;
import com.velogo.domain.enums.VehicleCategory;

import java.time.LocalDateTime;

public final class TripShareDtos {

    private TripShareDtos() {
    }

    public record ShareTokenResponse(
            String rideId,
            String token,
            String sharePath,
            LocalDateTime expiresAt,
            boolean active
    ) {
    }

    public record SharedTripStatusResponse(
            String rideId,
            String pickupAddress,
            String destAddress,
            RideStatus status,
            Integer etaMinutes,
            VehicleCategory vehicleCategory,
            LocalDateTime expiresAt
    ) {
    }
}

