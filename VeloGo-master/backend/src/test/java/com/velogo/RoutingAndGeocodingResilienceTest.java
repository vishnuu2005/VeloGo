package com.velogo;

import com.velogo.service.GeocodingService;
import com.velogo.service.RoutingService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RoutingAndGeocodingResilienceTest {

    @Test
    void routingServiceFallsBackToHaversineWhenOsrmUrlBlank() {
        RoutingService routingService = new RoutingService();
        ReflectionTestUtils.setField(routingService, "osrmUrl", "");
        ReflectionTestUtils.setField(routingService, "useFallbackHaversine", true);

        RoutingService.RouteInfo route = routingService.getRoute(
                new BigDecimal("12.9716"), new BigDecimal("77.5946"),
                new BigDecimal("12.9352"), new BigDecimal("77.6245")
        );

        assertNotNull(route);
        assertTrue(route.distanceKm().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(route.durationMinutes() >= 1);
        assertEquals(2, route.geometry().size());
        assertFalse(route.steps().isEmpty());
    }

    @Test
    void geocodingServiceRejectsShortQueriesAndNullCoordinates() {
        GeocodingService geocodingService = new GeocodingService();

        List<GeocodingService.GeoSearchResult> shortResults = geocodingService.searchLocations("a", null, null);
        assertTrue(shortResults.isEmpty());
        assertNull(geocodingService.reverseGeocode(null, 77.5946));
        assertNull(geocodingService.reverseGeocode(12.9716, null));
    }
}
