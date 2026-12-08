package com.velogo.controller;

import com.velogo.exception.BadRequestException;
import com.velogo.service.GeocodingService;
import com.velogo.service.RoutingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/geo")
@RequiredArgsConstructor
@Tag(name = "Geospatial & Mapping", description = "Address search, reverse geocoding, and road route calculation")
public class GeoController {

    private final GeocodingService geocodingService;
    private final RoutingService routingService;

    @GetMapping("/search")
    @Operation(summary = "Search real places, landmarks, and addresses with autocomplete")
    public ResponseEntity<List<GeocodingService.GeoSearchResult>> searchLocations(
            @RequestParam String q,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng
    ) {
        if (q == null || q.isBlank() || q.trim().length() > 200) {
            throw new BadRequestException("Search query must be between 1 and 200 characters.");
        }
        if (lat != null || lng != null) {
            if (lat == null || lng == null) {
                throw new BadRequestException("Both lat and lng must be provided together.");
            }
            validateCoordinates(lat, lng);
        }
        return ResponseEntity.ok(geocodingService.searchLocations(q, lat, lng));
    }

    @GetMapping("/reverse")
    @Operation(summary = "Reverse geocode coordinates into a human-readable address")
    public ResponseEntity<GeocodingService.GeoReverseResult> reverseGeocode(
            @RequestParam Double lat,
            @RequestParam Double lng
    ) {
        validateCoordinates(lat, lng);
        GeocodingService.GeoReverseResult result = geocodingService.reverseGeocode(lat, lng);
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(result);
    }

    @GetMapping("/route")
    @Operation(summary = "Calculate driving road route distance, duration, and road geometry")
    public ResponseEntity<RoutingService.RouteInfo> getRoute(
            @RequestParam BigDecimal fromLat,
            @RequestParam BigDecimal fromLng,
            @RequestParam BigDecimal toLat,
            @RequestParam BigDecimal toLng
    ) {
        if (fromLat == null || fromLng == null || toLat == null || toLng == null) {
            throw new BadRequestException("Origin and destination coordinates are required.");
        }
        validateCoordinates(fromLat.doubleValue(), fromLng.doubleValue());
        validateCoordinates(toLat.doubleValue(), toLng.doubleValue());
        return ResponseEntity.ok(routingService.getRoute(fromLat, fromLng, toLat, toLng));
    }

    private void validateCoordinates(Double lat, Double lng) {
        if (lat == null || lng == null
                || !Double.isFinite(lat) || !Double.isFinite(lng)
                || lat < -90.0 || lat > 90.0 || lng < -180.0 || lng > 180.0) {
            throw new BadRequestException("Coordinates must be within [-90, 90] latitude and [-180, 180] longitude.");
        }
    }
}
