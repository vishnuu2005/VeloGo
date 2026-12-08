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
    void topUpRejectsExcessiveAmountAndBlankUserId() {
        assertThrows(BadRequestException.class, () ->
                service.topUp(" ", new BigDecimal("100.00"), "Invalid"));
        assertThrows(BadRequestException.class, () ->
                service.topUp("u-cust-001", new BigDecimal("60000.00"), "Too large"));
    }

    @Test
    void topUpRejectsExceedingMaximumWalletBalance() {
        Wallet wallet = Wallet.builder()
                .id("w-1")
                .userId("u-cust-001")
                .balance(new BigDecimal("90000.00"))
                .updatedAt(LocalDateTime.now())
                .build();
        when(walletRepository.findByUserId("u-cust-001")).thenReturn(Optional.of(wallet));

        assertThrows(BadRequestException.class, () ->
                service.topUp("u-cust-001", new BigDecimal("20000.00"), "Overflow"));
        verify(walletRepository, never()).save(any());
    }
}

