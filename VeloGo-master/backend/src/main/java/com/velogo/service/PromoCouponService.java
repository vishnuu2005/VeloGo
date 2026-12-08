package com.velogo.service;

import com.velogo.domain.PromoCoupon;
import com.velogo.dto.PromoCouponDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.repository.PromoCouponRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PromoCouponService {

    private final PromoCouponRepository promoCouponRepository;

    public PromoCouponDtos.ValidateResponse validate(PromoCouponDtos.ValidateRequest request) {
        if (request == null || request.code() == null || request.code().isBlank()) {
            throw new BadRequestException("Promo code is required.");
        }
        if (request.fareAmount() == null || request.fareAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Fare amount must be greater than zero.");
        }
        String code = request.code().trim().toUpperCase();
        PromoCoupon coupon = promoCouponRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new BadRequestException("Promo code '" + code + "' is invalid."));

        if (coupon.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Promo code '" + code + "' has expired.");
        }

        if (coupon.getUsedCount() >= coupon.getUsageLimit()) {
            throw new BadRequestException("Promo code '" + code + "' has reached its usage limit.");
        }

        BigDecimal fare = request.fareAmount();
        if (fare.compareTo(coupon.getMinFare()) < 0) {
            throw new BadRequestException(
                    "Minimum fare of ₹" + coupon.getMinFare() + " is required to use '" + code + "'.");
        }

        BigDecimal rawDiscount = fare.multiply(coupon.getDiscountPercent())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal discountAmount = rawDiscount.min(coupon.getMaxDiscount()).min(fare);
        BigDecimal finalFare = fare.subtract(discountAmount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        return new PromoCouponDtos.ValidateResponse(
                true,
                coupon.getCode(),
                discountAmount,
                finalFare,
                "Promo code applied: saved ₹" + discountAmount
        );
    }

    @Transactional
    public PromoCouponDtos.PromoCouponResponse create(PromoCouponDtos.CreateRequest request) {
        if (request == null || request.code() == null || request.code().isBlank()) {
            throw new BadRequestException("Promo code is required.");
        }
        if (request.discountPercent() == null
                || request.discountPercent().compareTo(BigDecimal.ZERO) <= 0
                || request.discountPercent().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BadRequestException("Discount percent must be between 0 (exclusive) and 100.");
        }
        if (request.maxDiscount() == null || request.maxDiscount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Max discount must be greater than zero.");
        }
        if (request.minFare() == null || request.minFare().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Minimum fare cannot be negative.");
        }
        if (request.expiresAt() == null || !request.expiresAt().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Coupon expiry timestamp must be in the future.");
        }
        if (request.usageLimit() == null || request.usageLimit() < 1) {
            throw new BadRequestException("Usage limit must be at least 1.");
        }

        String normalizedCode = request.code().trim().toUpperCase();
        if (promoCouponRepository.findByCodeIgnoreCase(normalizedCode).isPresent()) {
            throw new BadRequestException("Promo code '" + normalizedCode + "' already exists.");
        }

        PromoCoupon coupon = PromoCoupon.builder()
                .id(UUID.randomUUID().toString())
                .code(normalizedCode)
                .discountPercent(request.discountPercent())
                .maxDiscount(request.maxDiscount())
                .minFare(request.minFare())
                .expiresAt(request.expiresAt())
                .usageLimit(request.usageLimit())
                .usedCount(0)
                .build();

        return toResponse(promoCouponRepository.save(coupon));
    }

    private PromoCouponDtos.PromoCouponResponse toResponse(PromoCoupon coupon) {
        return new PromoCouponDtos.PromoCouponResponse(
                coupon.getId(),
                coupon.getCode(),
                coupon.getDiscountPercent(),
                coupon.getMaxDiscount(),
                coupon.getMinFare(),
                coupon.getExpiresAt(),
                coupon.getUsageLimit(),
                coupon.getUsedCount()
        );
    }
}

