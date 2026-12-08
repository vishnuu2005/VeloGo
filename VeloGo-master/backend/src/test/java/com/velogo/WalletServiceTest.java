package com.velogo;

import com.velogo.domain.Wallet;
import com.velogo.domain.WalletTransaction;
import com.velogo.exception.BadRequestException;
import com.velogo.repository.WalletRepository;
import com.velogo.repository.WalletTransactionRepository;
import com.velogo.service.WalletService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private WalletTransactionRepository transactionRepository;

    private WalletService service;

    @BeforeEach
    void setUp() {
        service = new WalletService(walletRepository, transactionRepository);
    }

    @Test
    void topUpIncreasesBalanceAndRecordsCredit() {
        Wallet wallet = Wallet.builder()
                .id("w-1")
                .userId("u-cust-001")
                .balance(new BigDecimal("100.00"))
                .updatedAt(LocalDateTime.now())
                .build();
        when(walletRepository.findByUserId("u-cust-001")).thenReturn(Optional.of(wallet));
        when(walletRepository.save(any(Wallet.class))).thenAnswer(inv -> inv.getArgument(0));
        when(transactionRepository.save(any(WalletTransaction.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = service.topUp("u-cust-001", new BigDecimal("250.00"), "Top-up");

        assertEquals(new BigDecimal("350.00"), res.balance());
        verify(transactionRepository).save(any(WalletTransaction.class));
    }

    @Test
    void debitDeductsBalanceWhenSufficient() {
        Wallet wallet = Wallet.builder()
                .id("w-1")
                .userId("u-cust-001")
                .balance(new BigDecimal("300.00"))
                .updatedAt(LocalDateTime.now())
                .build();
        when(walletRepository.findByUserId("u-cust-001")).thenReturn(Optional.of(wallet));
        when(walletRepository.save(any(Wallet.class))).thenAnswer(inv -> inv.getArgument(0));
        when(transactionRepository.save(any(WalletTransaction.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = service.debit("u-cust-001", new BigDecimal("120.00"), "Ride fare");

        assertEquals(new BigDecimal("180.00"), res.balance());
        verify(transactionRepository).save(any(WalletTransaction.class));
    }

    @Test
    void debitRejectsInsufficientBalance() {
        Wallet wallet = Wallet.builder()
                .id("w-1")
                .userId("u-cust-001")
                .balance(new BigDecimal("50.00"))
                .updatedAt(LocalDateTime.now())
                .build();
        when(walletRepository.findByUserId("u-cust-001")).thenReturn(Optional.of(wallet));

        assertThrows(BadRequestException.class, () ->
                service.debit("u-cust-001", new BigDecimal("120.00"), "Ride fare"));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void topUpNormalizesHalfUpAndDoesNotEnforceUnapprovedCaps() {
        Wallet wallet = Wallet.builder()
                .id("w-1")
                .userId("u-cust-001")
                .balance(new BigDecimal("60000.00"))
                .updatedAt(LocalDateTime.now())
                .build();
        when(walletRepository.findByUserId("u-cust-001")).thenReturn(Optional.of(wallet));
        when(walletRepository.save(any(Wallet.class))).thenAnswer(inv -> inv.getArgument(0));
        when(transactionRepository.save(any(WalletTransaction.class))).thenAnswer(inv -> inv.getArgument(0));

        var roundedRes = service.topUp("u-cust-001", new BigDecimal("75000.125"), "Large top-up");

        assertEquals(new BigDecimal("135000.13"), roundedRes.balance());
        ArgumentCaptor<WalletTransaction> txCaptor = ArgumentCaptor.forClass(WalletTransaction.class);
        verify(transactionRepository).save(txCaptor.capture());
        assertEquals(new BigDecimal("75000.13"), txCaptor.getValue().getAmount());
    }

    @Test
    void topUpAndDebitAcceptMinimumHalfUpPositiveAmount() {
        Wallet wallet = Wallet.builder()
                .id("w-1")
                .userId("u-cust-001")
                .balance(new BigDecimal("1.00"))
                .updatedAt(LocalDateTime.now())
                .build();
        when(walletRepository.findByUserId("u-cust-001")).thenReturn(Optional.of(wallet));
        when(walletRepository.save(any(Wallet.class))).thenAnswer(inv -> inv.getArgument(0));
        when(transactionRepository.save(any(WalletTransaction.class))).thenAnswer(inv -> inv.getArgument(0));

        var topUpRes = service.topUp("u-cust-001", new BigDecimal("0.005"), "Round up");
        assertEquals(new BigDecimal("1.01"), topUpRes.balance());

        var debitRes = service.debit("u-cust-001", new BigDecimal("0.005"), "Round up debit");
        assertEquals(new BigDecimal("1.00"), debitRes.balance());

        ArgumentCaptor<WalletTransaction> txCaptor = ArgumentCaptor.forClass(WalletTransaction.class);
        verify(transactionRepository, times(2)).save(txCaptor.capture());
        assertEquals(new BigDecimal("0.01"), txCaptor.getAllValues().get(0).getAmount());
        assertEquals(new BigDecimal("0.01"), txCaptor.getAllValues().get(1).getAmount());
    }

    @Test
    void debitNormalizesHalfUpAmountBeforeUpdatingBalanceAndLedger() {
        Wallet wallet = Wallet.builder()
                .id("w-1")
                .userId("u-cust-001")
                .balance(new BigDecimal("300.00"))
                .updatedAt(LocalDateTime.now())
                .build();
        when(walletRepository.findByUserId("u-cust-001")).thenReturn(Optional.of(wallet));
        when(walletRepository.save(any(Wallet.class))).thenAnswer(inv -> inv.getArgument(0));
        when(transactionRepository.save(any(WalletTransaction.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = service.debit("u-cust-001", new BigDecimal("49.995"), "Normalized fare");

        assertEquals(new BigDecimal("250.00"), res.balance());
        ArgumentCaptor<WalletTransaction> txCaptor = ArgumentCaptor.forClass(WalletTransaction.class);
        verify(transactionRepository).save(txCaptor.capture());
        assertEquals(new BigDecimal("50.00"), txCaptor.getValue().getAmount());
    }

    @Test
    void topUpRejectsNullZeroAndNegativeAmounts() {
        assertThrows(BadRequestException.class, () -> service.topUp("u-cust-001", null, "Null"));
        assertThrows(BadRequestException.class, () -> service.topUp("u-cust-001", BigDecimal.ZERO, "Zero"));
        assertThrows(BadRequestException.class, () -> service.topUp("u-cust-001", new BigDecimal("-0.01"), "Neg small"));
        assertThrows(BadRequestException.class, () -> service.topUp("u-cust-001", new BigDecimal("-100.00"), "Neg"));
        verifyNoInteractions(walletRepository, transactionRepository);
    }

    @Test
    void debitRejectsNullZeroAndNegativeAmounts() {
        assertThrows(BadRequestException.class, () -> service.debit("u-cust-001", null, "Null"));
        assertThrows(BadRequestException.class, () -> service.debit("u-cust-001", BigDecimal.ZERO, "Zero"));
        assertThrows(BadRequestException.class, () -> service.debit("u-cust-001", new BigDecimal("-0.01"), "Neg small"));
        assertThrows(BadRequestException.class, () -> service.debit("u-cust-001", new BigDecimal("-100.00"), "Neg"));
        verifyNoInteractions(walletRepository, transactionRepository);
    }

    @Test
    void topUpAndDebitRejectAmountsThatRoundToZero() {
        for (String tiny : new String[]{"0.001", "0.004", "0.0001"}) {
            BigDecimal amount = new BigDecimal(tiny);
            assertThrows(BadRequestException.class, () -> service.topUp("u-cust-001", amount, "Tiny credit"));
            assertThrows(BadRequestException.class, () -> service.debit("u-cust-001", amount, "Tiny debit"));
        }
        verifyNoInteractions(walletRepository, transactionRepository);
    }

    @Test
    void walletOperationsRejectNullAndBlankUserId() {
        for (String invalidUserId : new String[]{null, "", "   "}) {
            assertThrows(BadRequestException.class, () -> service.getWallet(invalidUserId));
            assertThrows(BadRequestException.class, () -> service.topUp(invalidUserId, new BigDecimal("10.00"), "Top-up"));
            assertThrows(BadRequestException.class, () -> service.debit(invalidUserId, new BigDecimal("10.00"), "Debit"));
            assertThrows(BadRequestException.class, () -> service.getTransactions(invalidUserId));
        }
        verifyNoInteractions(walletRepository, transactionRepository);
    }
}

