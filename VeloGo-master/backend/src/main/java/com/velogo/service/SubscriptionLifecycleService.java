package com.velogo.service;

import com.velogo.domain.UserSubscription;
import com.velogo.domain.enums.SubscriptionStatus;
import com.velogo.exception.BadRequestException;
import com.velogo.exception.ResourceNotFoundException;
import com.velogo.repository.UserSubscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class SubscriptionLifecycleService {

    private final UserSubscriptionRepository subscriptionRepository;

    public record LifecycleResponse(
            String id,
            SubscriptionStatus status,
            LocalDateTime pausedAt,
            LocalDateTime nextRenewalDate
    ) {
    }

    @Transactional
    public LifecycleResponse pause(String id) {
        UserSubscription sub = findOrThrow(id);
        if (sub.getStatus() != SubscriptionStatus.ACTIVE) {
            throw new BadRequestException("Only ACTIVE subscriptions can be paused.");
        }
        sub.setStatus(SubscriptionStatus.PAUSED);
        sub.setPausedAt(LocalDateTime.now());
        sub.setAutoRenew(false);
        return toResponse(subscriptionRepository.save(sub));
    }

    @Transactional
    public LifecycleResponse resume(String id) {
        UserSubscription sub = findOrThrow(id);
        if (sub.getStatus() != SubscriptionStatus.PAUSED) {
            throw new BadRequestException("Only PAUSED subscriptions can be resumed.");
        }
        sub.setStatus(SubscriptionStatus.ACTIVE);
        sub.setPausedAt(null);
        sub.setAutoRenew(true);
        if (sub.getNextRenewalDate() == null || sub.getNextRenewalDate().isBefore(LocalDateTime.now())) {
            sub.setNextRenewalDate(LocalDateTime.now().plusMonths(1));
        }
        return toResponse(subscriptionRepository.save(sub));
    }

    @Transactional
    public LifecycleResponse cancel(String id) {
        UserSubscription sub = findOrThrow(id);
        if (sub.getStatus() == SubscriptionStatus.CANCELLED) {
            throw new BadRequestException("Subscription is already cancelled.");
        }
        sub.setStatus(SubscriptionStatus.CANCELLED);
        sub.setAutoRenew(false);
        return toResponse(subscriptionRepository.save(sub));
    }

    private UserSubscription findOrThrow(String id) {
        return subscriptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription not found with id: " + id));
    }

    private LifecycleResponse toResponse(UserSubscription sub) {
        return new LifecycleResponse(
                sub.getId(),
                sub.getStatus(),
                sub.getPausedAt(),
                sub.getNextRenewalDate()
        );
    }
}

