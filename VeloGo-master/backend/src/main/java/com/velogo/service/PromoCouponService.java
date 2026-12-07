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

