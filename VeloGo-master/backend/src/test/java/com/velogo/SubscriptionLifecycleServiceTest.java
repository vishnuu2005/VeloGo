package com.velogo;

import com.velogo.domain.UserSubscription;
import com.velogo.domain.enums.SubscriptionStatus;
import com.velogo.exception.BadRequestException;
import com.velogo.repository.UserSubscriptionRepository;
import com.velogo.service.SubscriptionLifecycleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionLifecycleServiceTest {

    @Mock
    private UserSubscriptionRepository repository;

    private SubscriptionLifecycleService service;

    @BeforeEach
    void setUp() {
        service = new SubscriptionLifecycleService(repository);
    }

    @Test
    void pauseAndResumeTransitionCleanly() {
        UserSubscription sub = UserSubscription.builder()
                .id("sub-1")
                .status(SubscriptionStatus.ACTIVE)
                .autoRenew(true)
                .build();
        when(repository.findById("sub-1")).thenReturn(Optional.of(sub));
        when(repository.save(any(UserSubscription.class))).thenAnswer(inv -> inv.getArgument(0));

        var paused = service.pause("sub-1");
        assertEquals(SubscriptionStatus.PAUSED, paused.status());
        assertNotNull(paused.pausedAt());

        var resumed = service.resume("sub-1");
        assertEquals(SubscriptionStatus.ACTIVE, resumed.status());
        assertNull(resumed.pausedAt());
        assertNotNull(resumed.nextRenewalDate());
    }

    @Test
    void resumeRejectsNonPausedSubscription() {
        UserSubscription sub = UserSubscription.builder()
                .id("sub-1")
                .status(SubscriptionStatus.ACTIVE)
                .build();
        when(repository.findById("sub-1")).thenReturn(Optional.of(sub));

        assertThrows(BadRequestException.class, () -> service.resume("sub-1"));
    }

    @Test
    void cancelUpdatesStatusAndRejectsDoubleCancel() {
        UserSubscription sub = UserSubscription.builder()
                .id("sub-1")
                .status(SubscriptionStatus.ACTIVE)
                .build();
        when(repository.findById("sub-1")).thenReturn(Optional.of(sub));
        when(repository.save(any(UserSubscription.class))).thenAnswer(inv -> inv.getArgument(0));

        var cancelled = service.cancel("sub-1");
        assertEquals(SubscriptionStatus.CANCELLED, cancelled.status());

        assertThrows(BadRequestException.class, () -> service.cancel("sub-1"));
    }
}

