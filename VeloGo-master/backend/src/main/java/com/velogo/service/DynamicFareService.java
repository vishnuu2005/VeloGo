package com.velogo.service;

import com.velogo.config.SurgePricingConfig;
import com.velogo.dto.DynamicFareDtos;
import com.velogo.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DynamicFareService {

    private static final BigDecimal BASE_FARE = new BigDecimal("35.00");
    private static final BigDecimal PER_KM_RATE = new BigDecimal("12.00");
    private static final BigDecimal PER_MINUTE_RATE = new BigDecimal("1.50");
    private static final BigDecimal DEFAULT_BASE_LEG_KM = new BigDecimal("5.00");
    private static final BigDecimal DEFAULT_WAYPOINT_LEG_KM = new BigDecimal("3.00");
    private static final int MINUTES_PER_KM = 3;
    private static final int DWELL_MINUTES_PER_STOP = 4;
    private static final int MAX_WAYPOINTS = 5;
    private static final BigDecimal MIN_SURGE = BigDecimal.ONE;
    private static final BigDecimal MAX_SURGE = new BigDecimal("3.00");

    private final SurgePricingConfig surgePricingConfig;

    public DynamicFareDtos.FareEstimateResponse estimate(DynamicFareDtos.FareEstimateRequest request) {
        if (request == null) {
            throw new BadRequestException("Fare estimate request is required.");
        }
        List<DynamicFareDtos.WaypointInput> waypoints = request.waypoints() == null ? List.of() : request.waypoints();
        if (waypoints.size() > MAX_WAYPOINTS) {
            throw new BadRequestException("A maximum of " + MAX_WAYPOINTS + " intermediate stops is supported.");
        }

        BigDecimal totalDistanceKm = DEFAULT_BASE_LEG_KM;
        for (DynamicFareDtos.WaypointInput wp : waypoints) {
            if (wp.legDistanceKm() != null && wp.legDistanceKm().compareTo(BigDecimal.ZERO) < 0) {
                throw new BadRequestException("Waypoint leg distance cannot be negative.");
            }
            BigDecimal leg = (wp.legDistanceKm() != null && wp.legDistanceKm().compareTo(BigDecimal.ZERO) > 0)
                    ? wp.legDistanceKm()
                    : DEFAULT_WAYPOINT_LEG_KM;
            totalDistanceKm = totalDistanceKm.add(leg);
        }

        int estimatedMinutes = totalDistanceKm.multiply(BigDecimal.valueOf(MINUTES_PER_KM))
                .setScale(0, RoundingMode.CEILING)
                .intValue() + (waypoints.size() * DWELL_MINUTES_PER_STOP);

        BigDecimal distanceFare = totalDistanceKm.multiply(PER_KM_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal timeFare = BigDecimal.valueOf(estimatedMinutes).multiply(PER_MINUTE_RATE).setScale(2, RoundingMode.HALF_UP);

        SurgePricingConfig.SurgeWindow surge = surgePricingConfig.resolveSurge(request.timestamp());
        BigDecimal clampedMultiplier = surge.multiplier().max(MIN_SURGE).min(MAX_SURGE);
        BigDecimal subtotal = BASE_FARE.add(distanceFare).add(timeFare);
        BigDecimal totalFare = subtotal.multiply(clampedMultiplier).setScale(2, RoundingMode.HALF_UP);

        return new DynamicFareDtos.FareEstimateResponse(
                BASE_FARE,
                distanceFare,
                timeFare,
                clampedMultiplier,
                totalFare,
                totalDistanceKm.setScale(2, RoundingMode.HALF_UP),
                estimatedMinutes,
                surge.label()
        );
    }
}

