package com.velogo.service;

import com.velogo.domain.LoyaltyAccount;
import com.velogo.domain.enums.LoyaltyTier;
import com.velogo.dto.LoyaltyDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.repository.LoyaltyAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LoyaltyService {

    private static final int SILVER_THRESHOLD = 500;
    private static final int GOLD_THRESHOLD = 1500;
    private static final BigDecimal RUPEES_PER_10_POINTS = new BigDecimal("5.00");

    private final LoyaltyAccountRepository loyaltyAccountRepository;

    @Transactional
    public LoyaltyDtos.LoyaltyAccountResponse getAccount(String userId) {
        validateUserId(userId);
        return toResponse(getOrCreate(userId));
    }

    @Transactional
    public LoyaltyDtos.LoyaltyAccountResponse earnPoints(String userId, int pointsToAdd) {
        validateUserId(userId);
        if (pointsToAdd <= 0) {
            throw new BadRequestException("Earned points must be positive.");
        }
        LoyaltyAccount account = getOrCreate(userId);
        int currentPoints = account.getPoints() != null ? account.getPoints() : 0;
        int updatedPoints;
        try {
            updatedPoints = Math.addExact(currentPoints, pointsToAdd);
        } catch (ArithmeticException ex) {
            throw new BadRequestException("Loyalty points balance exceeds maximum allowed points.");
        }
        account.setPoints(updatedPoints);
        account.setTier(resolveTier(updatedPoints));
        return toResponse(loyaltyAccountRepository.save(account));
    }

    @Transactional
    public LoyaltyDtos.RedeemResponse redeemPoints(String userId, int pointsToRedeem) {
        validateUserId(userId);
        if (pointsToRedeem < 10) {
            throw new BadRequestException("Minimum 10 points required to redeem a voucher.");
        }
        LoyaltyAccount account = getOrCreate(userId);
        if (account.getPoints() < pointsToRedeem) {
            throw new BadRequestException("Insufficient loyalty points.");
        }

        int remaining = account.getPoints() - pointsToRedeem;
        account.setPoints(remaining);
        account.setTier(resolveTier(remaining));
        loyaltyAccountRepository.save(account);

        BigDecimal discount = BigDecimal.valueOf(pointsToRedeem)
                .divide(BigDecimal.TEN, 2, RoundingMode.DOWN)
                .multiply(RUPEES_PER_10_POINTS)
                .setScale(2, RoundingMode.HALF_UP);

        String voucherCode = "VELO-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return new LoyaltyDtos.RedeemResponse(
                voucherCode,
                pointsToRedeem,
                discount,
                remaining,
                account.getTier()
        );
    }

    private void validateUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new BadRequestException("User ID is required for loyalty operations.");
        }
    }

    private LoyaltyAccount getOrCreate(String userId) {
        return loyaltyAccountRepository.findByUserId(userId)
                .orElseGet(() -> loyaltyAccountRepository.save(LoyaltyAccount.builder()
                        .id(UUID.randomUUID().toString())
                        .userId(userId)
                        .points(0)
                        .tier(LoyaltyTier.BRONZE)
                        .build()));
    }

    private LoyaltyTier resolveTier(int points) {
        if (points >= GOLD_THRESHOLD) return LoyaltyTier.GOLD;
        if (points >= SILVER_THRESHOLD) return LoyaltyTier.SILVER;
        return LoyaltyTier.BRONZE;
    }

    private LoyaltyDtos.LoyaltyAccountResponse toResponse(LoyaltyAccount account) {
        return new LoyaltyDtos.LoyaltyAccountResponse(
                account.getId(),
                account.getUserId(),
                account.getPoints(),
                account.getTier()
        );
    }
}
