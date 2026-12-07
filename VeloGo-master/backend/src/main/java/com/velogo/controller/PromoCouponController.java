package com.velogo.controller;

import com.velogo.dto.PromoCouponDtos;
import com.velogo.service.PromoCouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
@Tag(name = "Promo Coupons", description = "Validate and manage promotional discount coupons")
public class PromoCouponController {

    private final PromoCouponService promoCouponService;

    @PostMapping("/validate")
    @Operation(summary = "Validate a promo code against a fare amount")
    public ResponseEntity<PromoCouponDtos.ValidateResponse> validate(
            @Valid @RequestBody PromoCouponDtos.ValidateRequest request
    ) {
        return ResponseEntity.ok(promoCouponService.validate(request));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Operation(summary = "Create a new promo coupon (Admin)")
    public ResponseEntity<PromoCouponDtos.PromoCouponResponse> create(
            @Valid @RequestBody PromoCouponDtos.CreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(promoCouponService.create(request));
    }
}

