package com.velogo;

import com.velogo.domain.PromoCoupon;
import com.velogo.dto.PromoCouponDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.repository.PromoCouponRepository;
import com.velogo.service.PromoCouponService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PromoCouponServiceTest {

    @Mock
    private PromoCouponRepository repository;

    private PromoCouponService service;

    @BeforeEach
    void setUp() {
        service = new PromoCouponService(repository);
    }

    @Test
    void validatesEligibleCouponAndCapsAtMaxDiscount() {
        PromoCoupon coupon = PromoCoupon.builder()
                .id("c-1")
                .code("VELO50")
                .discountPercent(new BigDecimal("50.00"))
                .maxDiscount(new BigDecimal("75.00"))
                .minFare(new BigDecimal("100.00"))
                .expiresAt(LocalDateTime.now().plusDays(5))
                .usageLimit(100)
                .usedCount(10)
                .build();
        when(repository.findByCodeIgnoreCase("VELO50")).thenReturn(Optional.of(coupon));

        var res = service.validate(new PromoCouponDtos.ValidateRequest("velo50", new BigDecimal("200.00")));

        assertTrue(res.valid());
        assertEquals(new BigDecimal("75.00"), res.discountAmount());
        assertEquals(new BigDecimal("125.00"), res.finalFare());
    }

    @Test
    void rejectsExpiredCoupon() {
        PromoCoupon coupon = PromoCoupon.builder()
                .id("c-2")
                .code("OLD10")
                .discountPercent(new BigDecimal("10.00"))
                .maxDiscount(new BigDecimal("50.00"))
                .minFare(new BigDecimal("50.00"))
                .expiresAt(LocalDateTime.now().minusDays(1))
                .usageLimit(100)
                .usedCount(0)
                .build();
        when(repository.findByCodeIgnoreCase("OLD10")).thenReturn(Optional.of(coupon));

        assertThrows(BadRequestException.class, () ->
                service.validate(new PromoCouponDtos.ValidateRequest("OLD10", new BigDecimal("200.00"))));
    }

    @Test
    void rejectsWhenFareBelowMinimum() {
        PromoCoupon coupon = PromoCoupon.builder()
                .id("c-3")
                .code("MIN200")
                .discountPercent(new BigDecimal("20.00"))
                .maxDiscount(new BigDecimal("50.00"))
                .minFare(new BigDecimal("200.00"))
                .expiresAt(LocalDateTime.now().plusDays(5))
                .usageLimit(100)
                .usedCount(0)
                .build();
        when(repository.findByCodeIgnoreCase("MIN200")).thenReturn(Optional.of(coupon));

        assertThrows(BadRequestException.class, () ->
                service.validate(new PromoCouponDtos.ValidateRequest("MIN200", new BigDecimal("150.00"))));
    }

    @Test
    void rejectsWhenUsageLimitReached() {
        PromoCoupon coupon = PromoCoupon.builder()
                .id("c-4")
                .code("LIMIT1")
                .discountPercent(new BigDecimal("20.00"))
                .maxDiscount(new BigDecimal("50.00"))
                .minFare(new BigDecimal("50.00"))
                .expiresAt(LocalDateTime.now().plusDays(5))
                .usageLimit(5)
                .usedCount(5)
                .build();
        when(repository.findByCodeIgnoreCase("LIMIT1")).thenReturn(Optional.of(coupon));

        assertThrows(BadRequestException.class, () ->
                service.validate(new PromoCouponDtos.ValidateRequest("LIMIT1", new BigDecimal("200.00"))));
    }

    @Test
    void createRejectsOutOfRangeDiscountAndPastExpiry() {
        assertThrows(BadRequestException.class, () ->
                service.create(new PromoCouponDtos.CreateRequest(
                        "BAD150", new BigDecimal("150.00"), new BigDecimal("50.00"),
                        new BigDecimal("100.00"), LocalDateTime.now().plusDays(2), 10
                )));
        assertThrows(BadRequestException.class, () ->
                service.create(new PromoCouponDtos.CreateRequest(
                        "PAST", new BigDecimal("20.00"), new BigDecimal("50.00"),
                        new BigDecimal("100.00"), LocalDateTime.now().minusDays(1), 10
                )));
    }

    @Test
    void validateRejectsBlankCodeOrNonPositiveFare() {
        assertThrows(BadRequestException.class, () ->
                service.validate(new PromoCouponDtos.ValidateRequest("  ", new BigDecimal("100.00"))));
        assertThrows(BadRequestException.class, () ->
                service.validate(new PromoCouponDtos.ValidateRequest("VELO50", BigDecimal.ZERO)));
    }
}

