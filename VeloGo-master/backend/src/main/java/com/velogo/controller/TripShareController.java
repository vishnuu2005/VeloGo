package com.velogo.controller;

import com.velogo.dto.TripShareDtos;
import com.velogo.service.TripShareService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rides")
@RequiredArgsConstructor
@Tag(name = "Trip Sharing", description = "Generate and view public live trip tracking links")
public class TripShareController {

    private final TripShareService tripShareService;

    @PostMapping("/{rideId}/share")
    @Operation(summary = "Generate an expiring shareable tracking token for a ride")
    public ResponseEntity<TripShareDtos.ShareTokenResponse> createShareToken(@PathVariable String rideId) {
        return ResponseEntity.ok(tripShareService.createShareToken(rideId));
    }

    @GetMapping("/shared/{token}")
    @Operation(summary = "Public read-only live trip status by share token")
    public ResponseEntity<TripShareDtos.SharedTripStatusResponse> getSharedTrip(@PathVariable String token) {
        return ResponseEntity.ok(tripShareService.getSharedTripStatus(token));
    }
}

