package com.velogo;

import com.velogo.config.SurgePricingConfig;
import com.velogo.dto.DynamicFareDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.service.DynamicFareService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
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
    void rejectsNullRequestAndBlankPickupOrDrop() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 10, 14, 0);

        assertThrows(BadRequestException.class, () -> service.estimate(null));
        assertThrows(BadRequestException.class, () -> service.estimate(
                new DynamicFareDtos.FareEstimateRequest(null, "Airport", List.of(), now)
        ));
        assertThrows(BadRequestException.class, () -> service.estimate(
                new DynamicFareDtos.FareEstimateRequest("   ", "Airport", List.of(), now)
        ));
        assertThrows(BadRequestException.class, () -> service.estimate(
                new DynamicFareDtos.FareEstimateRequest("MG Road", null, List.of(), now)
        ));
        assertThrows(BadRequestException.class, () -> service.estimate(
                new DynamicFareDtos.FareEstimateRequest("MG Road", "   ", List.of(), now)
        ));
    }

    @Test
    void allowsUpToTenIntermediateWaypointsForMultiStopPlannerCompatibility() {
        LocalDateTime offPeak = LocalDateTime.of(2026, 12, 10, 14, 0);
        List<DynamicFareDtos.WaypointInput> tenStops = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            tenStops.add(new DynamicFareDtos.WaypointInput("Stop " + i, null));
        }

        var res = service.estimate(new DynamicFareDtos.FareEstimateRequest("Origin", "Dest", tenStops, offPeak));

        // Base 5.00 km + (10 * default 3.00 km) = 35.00 km; duration = 35*3 + 10*4 = 145 min
        assertEquals(new BigDecimal("35.00"), res.estimatedDistanceKm());
        assertEquals(145, res.estimatedDurationMinutes());
        assertEquals(new BigDecimal("672.50"), res.totalFare());
    }

    @Test
    void rejectsMoreThanTenWaypoints() {
        LocalDateTime offPeak = LocalDateTime.of(2026, 12, 10, 14, 0);
        List<DynamicFareDtos.WaypointInput> elevenStops = new ArrayList<>();
        for (int i = 1; i <= 11; i++) {
            elevenStops.add(new DynamicFareDtos.WaypointInput("Stop " + i, BigDecimal.ONE));
        }

        assertThrows(BadRequestException.class, () -> service.estimate(
                new DynamicFareDtos.FareEstimateRequest("Origin", "Dest", elevenStops, offPeak)
        ));
    }

    @Test
    void rejectsNullWaypointEntryBlankAddressAndNegativeLegDistance() {
        LocalDateTime offPeak = LocalDateTime.of(2026, 12, 10, 14, 0);
        List<DynamicFareDtos.WaypointInput> withNull = Arrays.asList(
                new DynamicFareDtos.WaypointInput("Valid", BigDecimal.ONE),
                null
        );

        assertThrows(BadRequestException.class, () -> service.estimate(
                new DynamicFareDtos.FareEstimateRequest("Origin", "Dest", withNull, offPeak)
        ));
        assertThrows(BadRequestException.class, () -> service.estimate(
                new DynamicFareDtos.FareEstimateRequest(
                        "Origin", "Dest",
                        List.of(new DynamicFareDtos.WaypointInput("   ", BigDecimal.ONE)),
                        offPeak
                )
        ));
        assertThrows(BadRequestException.class, () -> service.estimate(
                new DynamicFareDtos.FareEstimateRequest(
                        "Origin", "Dest",
                        List.of(new DynamicFareDtos.WaypointInput("Stop", new BigDecimal("-2.00"))),
                        offPeak
                )
        ));
    }

    @Test
    void preservesConfiguredSurgeWithoutUnapprovedClamping() {
        SurgePricingConfig customConfig = new SurgePricingConfig() {
            @Override
            public SurgeWindow resolveSurge(LocalDateTime timestamp) {
                return new SurgeWindow(new BigDecimal("3.50"), "Extreme Demand");
            }
        };
        DynamicFareService customService = new DynamicFareService(customConfig);
        LocalDateTime now = LocalDateTime.of(2026, 12, 10, 14, 0);

        var res = customService.estimate(new DynamicFareDtos.FareEstimateRequest("Origin", "Dest", null, now));

        assertEquals(new BigDecimal("3.50"), res.surgeMultiplier());
        assertEquals(new BigDecimal("411.25"), res.totalFare());
    }
}

