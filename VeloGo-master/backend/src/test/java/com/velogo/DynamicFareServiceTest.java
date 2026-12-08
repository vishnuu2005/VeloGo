package com.velogo;

import com.velogo.config.SurgePricingConfig;
import com.velogo.dto.DynamicFareDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.service.DynamicFareService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DynamicFareServiceTest {

    private DynamicFareService service;

    @BeforeEach
    void setUp() {
        service = new DynamicFareService(new SurgePricingConfig());
    }

    @Test
    void calculatesStandardBaseFareWithoutWaypoints() {
        LocalDateTime offPeak = LocalDateTime.of(2026, 12, 10, 14, 0);
        var res = service.estimate(new DynamicFareDtos.FareEstimateRequest(
                "Indiranagar", "MG Road", List.of(), offPeak
        ));

        assertEquals(new BigDecimal("35.00"), res.baseFare());
        assertEquals(new BigDecimal("1.00"), res.surgeMultiplier());
        assertEquals(new BigDecimal("117.50"), res.totalFare());
    }

    @Test
    void addsMultiStopDistanceAndDwellTime() {
        LocalDateTime offPeak = LocalDateTime.of(2026, 12, 10, 14, 0);
        var res = service.estimate(new DynamicFareDtos.FareEstimateRequest(
                "Indiranagar",
                "Airport",
                List.of(
                        new DynamicFareDtos.WaypointInput("MG Road", new BigDecimal("4.00")),
                        new DynamicFareDtos.WaypointInput("Hebbal", new BigDecimal("6.00"))
                ),
                offPeak
        ));

        assertEquals(new BigDecimal("15.00"), res.estimatedDistanceKm());
        assertTrue(res.totalFare().compareTo(new BigDecimal("117.50")) > 0);
    }

    @Test
    void appliesPeakHourSurgeMultiplier() {
        LocalDateTime eveningPeak = LocalDateTime.of(2026, 12, 10, 18, 30);
        var res = service.estimate(new DynamicFareDtos.FareEstimateRequest(
                "Indiranagar", "Whitefield", List.of(), eveningPeak
        ));

        assertEquals(new BigDecimal("1.50"), res.surgeMultiplier());
        assertEquals(new BigDecimal("176.25"), res.totalFare());
    }

    @Test
    void rejectsExcessiveWaypointsAndNegativeLegDistance() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 10, 14, 0);
        List<DynamicFareDtos.WaypointInput> sixStops = List.of(
                new DynamicFareDtos.WaypointInput("A", BigDecimal.ONE),
                new DynamicFareDtos.WaypointInput("B", BigDecimal.ONE),
                new DynamicFareDtos.WaypointInput("C", BigDecimal.ONE),
                new DynamicFareDtos.WaypointInput("D", BigDecimal.ONE),
                new DynamicFareDtos.WaypointInput("E", BigDecimal.ONE),
                new DynamicFareDtos.WaypointInput("F", BigDecimal.ONE)
        );
        assertThrows(BadRequestException.class, () -> service.estimate(
                new DynamicFareDtos.FareEstimateRequest("Origin", "Dest", sixStops, now)
        ));

        assertThrows(BadRequestException.class, () -> service.estimate(
                new DynamicFareDtos.FareEstimateRequest(
                        "Origin", "Dest",
                        List.of(new DynamicFareDtos.WaypointInput("Stop", new BigDecimal("-2.0"))),
                        now
                )
        ));
    }
}

