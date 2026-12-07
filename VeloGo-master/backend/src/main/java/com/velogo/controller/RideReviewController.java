package com.velogo.controller;

import com.velogo.dto.RideReviewDtos;
import com.velogo.service.RideReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
@Tag(name = "Driver Reviews", description = "Submit post-trip driver reviews and fetch rating summaries")
public class RideReviewController {

    private final RideReviewService rideReviewService;

    @PostMapping
    @Operation(summary = "Submit a driver review for a completed ride")
    public ResponseEntity<RideReviewDtos.ReviewResponse> submitReview(
            @Valid @RequestBody RideReviewDtos.CreateReviewRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(rideReviewService.submitReview(request));
    }

    @GetMapping("/driver/{driverId}/summary")
    @Operation(summary = "Get average rating and recent reviews for a driver")
    public ResponseEntity<RideReviewDtos.DriverRatingSummaryResponse> getDriverSummary(
            @PathVariable String driverId
    ) {
        return ResponseEntity.ok(rideReviewService.getDriverSummary(driverId));
    }
}

