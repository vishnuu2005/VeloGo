package com.velogo.controller;

import com.velogo.dto.WalletDtos;
import com.velogo.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wallet")
@RequiredArgsConstructor
@Tag(name = "VeloWallet", description = "Wallet balance, top-ups, debits, and transaction ledger")
public class WalletController {

    private final WalletService walletService;

    @GetMapping("/{userId}")
    @Operation(summary = "Get wallet balance for a user")
    public ResponseEntity<WalletDtos.WalletResponse> getWallet(@PathVariable String userId) {
        return ResponseEntity.ok(walletService.getWallet(userId));
    }

    @PostMapping("/{userId}/topup")
    @Operation(summary = "Top up a user's VeloWallet balance")
    public ResponseEntity<WalletDtos.WalletResponse> topUp(
            @PathVariable String userId,
            @Valid @RequestBody WalletDtos.AmountRequest request
    ) {
        return ResponseEntity.ok(walletService.topUp(userId, request.amount(), request.reference()));
    }

    @PostMapping("/{userId}/debit")
    @Operation(summary = "Debit a user's VeloWallet balance")
    public ResponseEntity<WalletDtos.WalletResponse> debit(
            @PathVariable String userId,
            @Valid @RequestBody WalletDtos.AmountRequest request
    ) {
        return ResponseEntity.ok(walletService.debit(userId, request.amount(), request.reference()));
    }

    @GetMapping("/{userId}/transactions")
    @Operation(summary = "Get transaction ledger for a user's wallet")
    public ResponseEntity<List<WalletDtos.WalletTransactionResponse>> getTransactions(@PathVariable String userId) {
        return ResponseEntity.ok(walletService.getTransactions(userId));
    }
}
