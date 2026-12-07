package com.velogo.controller;

import com.velogo.dto.TravelInsightsDtos;
import com.velogo.service.TravelInsightsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/insights")
@RequiredArgsConstructor
@Tag(name = "Travel Insights", description = "Monthly ride count, total spend, peak travel day, and CO2 savings")
public class TravelInsightsController {

    private final TravelInsightsService travelInsightsService;

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get travel insights summary for a user")
    public ResponseEntity<TravelInsightsDtos.UserInsightsResponse> getUserInsights(@PathVariable String userId) {
        return ResponseEntity.ok(travelInsightsService.getUserInsights(userId));
    }
}

