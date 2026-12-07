package com.velogo.controller;

import com.velogo.dto.LoyaltyDtos;
import com.velogo.service.LoyaltyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/loyalty")
@RequiredArgsConstructor
@Tag(name = "Loyalty & Rewards", description = "Track loyalty points, tier upgrades, and voucher redemptions")
public class LoyaltyController {

    private final LoyaltyService loyaltyService;

    @GetMapping("/{userId}")
    @Operation(summary = "Get loyalty account points and tier for a user")
    public ResponseEntity<LoyaltyDtos.LoyaltyAccountResponse> getAccount(@PathVariable String userId) {
        return ResponseEntity.ok(loyaltyService.getAccount(userId));
    }

    @PostMapping("/{userId}/earn")
    @Operation(summary = "Accrue loyalty points for a completed ride")
    public ResponseEntity<LoyaltyDtos.LoyaltyAccountResponse> earn(
            @PathVariable String userId,
            @Valid @RequestBody LoyaltyDtos.EarnRequest request
    ) {
        return ResponseEntity.ok(loyaltyService.earnPoints(userId, request.points()));
    }

    @PostMapping("/{userId}/redeem")
    @Operation(summary = "Redeem loyalty points for a discount voucher")
    public ResponseEntity<LoyaltyDtos.RedeemResponse> redeem(
            @PathVariable String userId,
            @Valid @RequestBody LoyaltyDtos.RedeemRequest request
    ) {
        return ResponseEntity.ok(loyaltyService.redeemPoints(userId, request.points()));
    }
}
