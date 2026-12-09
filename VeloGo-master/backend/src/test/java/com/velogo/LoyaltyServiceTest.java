package com.velogo;

import com.velogo.domain.LoyaltyAccount;
import com.velogo.domain.enums.LoyaltyTier;
import com.velogo.exception.BadRequestException;
import com.velogo.repository.LoyaltyAccountRepository;
import com.velogo.service.LoyaltyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoyaltyServiceTest {

    @Mock
    private LoyaltyAccountRepository repository;

    private LoyaltyService service;

    @BeforeEach
    void setUp() {
        service = new LoyaltyService(repository);
    }

    @Test
    void earnPointsUpgradesTierToSilverAndGold() {
        LoyaltyAccount account = LoyaltyAccount.builder()
                .id("l-1")
                .userId("u-cust-001")
                .points(450)
                .tier(LoyaltyTier.BRONZE)
                .build();
        when(repository.findByUserId("u-cust-001")).thenReturn(Optional.of(account));
        when(repository.save(any(LoyaltyAccount.class))).thenAnswer(inv -> inv.getArgument(0));

        var silver = service.earnPoints("u-cust-001", 100);
        assertEquals(LoyaltyTier.SILVER, silver.tier());

        var gold = service.earnPoints("u-cust-001", 1000);
        assertEquals(LoyaltyTier.GOLD, gold.tier());
    }

    @Test
    void redeemPointsGeneratesVoucherAndDeductsBalance() {
        LoyaltyAccount account = LoyaltyAccount.builder()
                .id("l-1")
                .userId("u-cust-001")
                .points(200)
                .tier(LoyaltyTier.BRONZE)
                .build();
        when(repository.findByUserId("u-cust-001")).thenReturn(Optional.of(account));
        when(repository.save(any(LoyaltyAccount.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = service.redeemPoints("u-cust-001", 100);

        assertTrue(res.voucherCode().startsWith("VELO-"));
        assertEquals(new BigDecimal("50.00"), res.discountAmount());
        assertEquals(100, res.remainingPoints());
    }

    @Test
    void redeemRejectsInsufficientPoints() {
        LoyaltyAccount account = LoyaltyAccount.builder()
                .id("l-1")
                .userId("u-cust-001")
                .points(20)
                .tier(LoyaltyTier.BRONZE)
                .build();
        when(repository.findByUserId("u-cust-001")).thenReturn(Optional.of(account));

        assertThrows(BadRequestException.class, () -> service.redeemPoints("u-cust-001", 50));
    }

    @Test
    void earnPointsAllowsLargeEarnWithoutUnapprovedPerTransactionCap() {
        LoyaltyAccount account = LoyaltyAccount.builder()
                .id("l-1")
                .userId("u-cust-001")
                .points(100)
                .tier(LoyaltyTier.BRONZE)
                .build();
        when(repository.findByUserId("u-cust-001")).thenReturn(Optional.of(account));
        when(repository.save(any(LoyaltyAccount.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = service.earnPoints("u-cust-001", 50_000);

        assertEquals(50_100, res.points());
        assertEquals(LoyaltyTier.GOLD, res.tier());
        verify(repository).save(account);
    }

    @Test
    void earnPointsTranslatesIntegerOverflowToBadRequestException() {
        LoyaltyAccount nearMax = LoyaltyAccount.builder()
                .id("l-1")
                .userId("u-cust-001")
                .points(Integer.MAX_VALUE - 5)
                .tier(LoyaltyTier.GOLD)
                .build();
        when(repository.findByUserId("u-cust-001")).thenReturn(Optional.of(nearMax));

        assertThrows(BadRequestException.class, () -> service.earnPoints("u-cust-001", 10));
        assertThrows(BadRequestException.class, () -> service.earnPoints("u-cust-001", Integer.MAX_VALUE));
        assertEquals(Integer.MAX_VALUE - 5, nearMax.getPoints());
        verify(repository, never()).save(any());
    }

    @Test
    void loyaltyOperationsRejectNullAndBlankUserIdsWithoutRepositoryAccess() {
        for (String invalidUserId : new String[]{null, "", "   "}) {
            assertThrows(BadRequestException.class, () -> service.getAccount(invalidUserId));
            assertThrows(BadRequestException.class, () -> service.earnPoints(invalidUserId, 100));
            assertThrows(BadRequestException.class, () -> service.redeemPoints(invalidUserId, 10));
        }
        verifyNoInteractions(repository);
    }

    @Test
    void earnAndRedeemRejectInvalidPointAmounts() {
        assertThrows(BadRequestException.class, () -> service.earnPoints("u-cust-001", 0));
        assertThrows(BadRequestException.class, () -> service.earnPoints("u-cust-001", -25));
        assertThrows(BadRequestException.class, () -> service.redeemPoints("u-cust-001", 9));
        assertThrows(BadRequestException.class, () -> service.redeemPoints("u-cust-001", 0));
        verifyNoInteractions(repository);
    }
}

