package com.velogo;

import com.velogo.domain.CaptainProfile;
import com.velogo.domain.Ride;
import com.velogo.domain.User;
import com.velogo.domain.enums.RideStatus;
import com.velogo.domain.enums.VerificationStatus;
import com.velogo.dto.AuthDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.repository.CaptainProfileRepository;
import com.velogo.repository.RideRepository;
import com.velogo.service.CaptainService;
import com.velogo.service.NotificationService;
import com.velogo.websocket.RideEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CaptainServiceTest {

    @Mock
    private CaptainProfileRepository captainRepository;
    @Mock
    private RideRepository rideRepository;
    @Mock
    private RideEventPublisher eventPublisher;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private CaptainService captainService;

    @Test
    void toggleAvailabilityRejectsCaptainWithActiveRide() {
        User user = User.builder().id("u-cap-1").fullName("Ravi").build();
        CaptainProfile captain = CaptainProfile.builder()
                .id("cap-1")
                .user(user)
                .verificationStatus(VerificationStatus.APPROVED)
                .online(true)
                .available(false)
                .ratingAvg(new BigDecimal("4.90"))
                .build();
        Ride activeRide = Ride.builder().id("ride-1").status(RideStatus.IN_PROGRESS).build();

        when(captainRepository.findByUserId("u-cap-1")).thenReturn(Optional.of(captain));
        when(rideRepository.findActiveRidesForCaptain("cap-1")).thenReturn(List.of(activeRide));

        assertThrows(BadRequestException.class, () -> captainService.toggleAvailability("u-cap-1", false));
        assertThrows(BadRequestException.class, () -> captainService.toggleAvailability("u-cap-1", true));
    }

    @Test
    void toggleAvailabilityAllowsIdleApprovedCaptain() {
        User user = User.builder().id("u-cap-2").fullName("Kiran").build();
        CaptainProfile captain = CaptainProfile.builder()
                .id("cap-2")
                .user(user)
                .verificationStatus(VerificationStatus.APPROVED)
                .online(false)
                .available(false)
                .ratingAvg(new BigDecimal("4.85"))
                .build();

        when(captainRepository.findByUserId("u-cap-2")).thenReturn(Optional.of(captain));
        when(rideRepository.findActiveRidesForCaptain("cap-2")).thenReturn(List.of());
        when(captainRepository.save(any(CaptainProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthDtos.CaptainSummaryDto dto = captainService.toggleAvailability("u-cap-2", true);
        assertTrue(dto.online());
        assertTrue(dto.available());
    }
}
