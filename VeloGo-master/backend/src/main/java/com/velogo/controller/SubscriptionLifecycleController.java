package com.velogo.controller;

import com.velogo.service.SubscriptionLifecycleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/subscriptions")
@RequiredArgsConstructor
@Tag(name = "Subscription Lifecycle", description = "Pause, resume, and cancel recurring subscriptions")
public class SubscriptionLifecycleController {

    private final SubscriptionLifecycleService lifecycleService;

    @PatchMapping("/{id}/pause")
    @Operation(summary = "Pause an active subscription")
    public ResponseEntity<SubscriptionLifecycleService.LifecycleResponse> pause(@PathVariable String id) {
        return ResponseEntity.ok(lifecycleService.pause(id));
    }

    @PatchMapping("/{id}/resume")
    @Operation(summary = "Resume a paused subscription")
    public ResponseEntity<SubscriptionLifecycleService.LifecycleResponse> resume(@PathVariable String id) {
        return ResponseEntity.ok(lifecycleService.resume(id));
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancel a subscription")
    public ResponseEntity<SubscriptionLifecycleService.LifecycleResponse> cancel(@PathVariable String id) {
        return ResponseEntity.ok(lifecycleService.cancel(id));
    }
}

