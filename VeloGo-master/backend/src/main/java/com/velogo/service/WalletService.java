package com.velogo.service;

import com.velogo.domain.Wallet;
import com.velogo.domain.WalletTransaction;
import com.velogo.domain.enums.WalletTransactionType;
import com.velogo.dto.WalletDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.repository.WalletRepository;
import com.velogo.repository.WalletTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WalletService {

    private static final BigDecimal MAX_SINGLE_TOPUP = new BigDecimal("50000.00");
    private static final BigDecimal MAX_WALLET_BALANCE = new BigDecimal("100000.00");

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;

    @Transactional
    public WalletDtos.WalletResponse getWallet(String userId) {
        validateUserId(userId);
        return toWalletResponse(getOrCreateWallet(userId));
    }

    @Transactional
    public WalletDtos.WalletResponse topUp(String userId, BigDecimal amount, String reference) {
        validateUserId(userId);
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Top-up amount must be greater than zero.");
        }
        BigDecimal normalizedAmount = amount.setScale(2, RoundingMode.HALF_UP);
        if (normalizedAmount.compareTo(MAX_SINGLE_TOPUP) > 0) {
            throw new BadRequestException("Single wallet top-up cannot exceed ₹50,000.");
        }

        Wallet wallet = getOrCreateWallet(userId);
        BigDecimal updatedBalance = wallet.getBalance().add(normalizedAmount);
        if (updatedBalance.compareTo(MAX_WALLET_BALANCE) > 0) {
            throw new BadRequestException("Wallet balance cannot exceed ₹1,00,000.");
        }
        wallet.setBalance(updatedBalance);
        wallet.setUpdatedAt(LocalDateTime.now());
        Wallet saved = walletRepository.save(wallet);

        recordTransaction(
                saved.getId(),
                WalletTransactionType.CREDIT,
                normalizedAmount,
                reference == null || reference.isBlank() ? "Wallet top-up" : reference.trim()
        );

        return toWalletResponse(saved);
    }

    @Transactional
    public WalletDtos.WalletResponse debit(String userId, BigDecimal amount, String reference) {
        validateUserId(userId);
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Debit amount must be greater than zero.");
        }
        BigDecimal normalizedAmount = amount.setScale(2, RoundingMode.HALF_UP);

        Wallet wallet = getOrCreateWallet(userId);
        if (wallet.getBalance().compareTo(normalizedAmount) < 0) {
            throw new BadRequestException("Insufficient VeloWallet balance.");
        }

        wallet.setBalance(wallet.getBalance().subtract(normalizedAmount));
        wallet.setUpdatedAt(LocalDateTime.now());
        Wallet saved = walletRepository.save(wallet);

        recordTransaction(
                saved.getId(),
                WalletTransactionType.DEBIT,
                normalizedAmount,
                reference == null || reference.isBlank() ? "Ride payment" : reference.trim()
        );

        return toWalletResponse(saved);
    }

    @Transactional
    public List<WalletDtos.WalletTransactionResponse> getTransactions(String userId) {
        validateUserId(userId);
        Wallet wallet = getOrCreateWallet(userId);
        return transactionRepository.findByWalletIdOrderByCreatedAtDesc(wallet.getId())
                .stream()
                .map(this::toTransactionResponse)
                .toList();
    }

    private void validateUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new BadRequestException("User ID is required for wallet operations.");
        }
    }

    private Wallet getOrCreateWallet(String userId) {
        return walletRepository.findByUserId(userId)
                .orElseGet(() -> walletRepository.save(Wallet.builder()
                        .id(UUID.randomUUID().toString())
                        .userId(userId)
                        .balance(BigDecimal.ZERO)
                        .updatedAt(LocalDateTime.now())
                        .build()));
    }

    private void recordTransaction(String walletId, WalletTransactionType type, BigDecimal amount, String reference) {
        WalletTransaction tx = WalletTransaction.builder()
                .id(UUID.randomUUID().toString())
                .walletId(walletId)
                .type(type)
                .amount(amount)
                .reference(reference)
                .createdAt(LocalDateTime.now())
                .build();
        transactionRepository.save(tx);
    }

    private WalletDtos.WalletResponse toWalletResponse(Wallet wallet) {
        return new WalletDtos.WalletResponse(
                wallet.getId(),
                wallet.getUserId(),
                wallet.getBalance(),
                wallet.getUpdatedAt()
        );
    }

    private WalletDtos.WalletTransactionResponse toTransactionResponse(WalletTransaction tx) {
        return new WalletDtos.WalletTransactionResponse(
                tx.getId(),
                tx.getWalletId(),
                tx.getType(),
                tx.getAmount(),
                tx.getReference(),
                tx.getCreatedAt()
        );
    }
}
