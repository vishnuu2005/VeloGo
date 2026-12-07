package com.velogo.controller;

import com.velogo.dto.DynamicFareDtos;
import com.velogo.service.DynamicFareService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/fares")
@RequiredArgsConstructor
@Tag(name = "Dynamic Fares", description = "Multi-leg dynamic fare estimation with peak-hour surge pricing")
public class DynamicFareController {

    private final DynamicFareService dynamicFareService;

    @PostMapping("/estimate")
    @Operation(summary = "Estimate multi-leg fare with peak-hour surge multiplier")
    public ResponseEntity<DynamicFareDtos.FareEstimateResponse> estimate(
            @Valid @RequestBody DynamicFareDtos.FareEstimateRequest request
    ) {
        return ResponseEntity.ok(dynamicFareService.estimate(request));
    }
}

