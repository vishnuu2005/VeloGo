package com.velogo;

import com.velogo.domain.Ride;
import com.velogo.domain.TripShareToken;
import com.velogo.domain.enums.RideStatus;
import com.velogo.domain.enums.VehicleCategory;
import com.velogo.exception.BadRequestException;
import com.velogo.exception.ResourceNotFoundException;
import com.velogo.repository.RideRepository;
import com.velogo.repository.TripShareTokenRepository;
import com.velogo.service.TripShareService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TripShareServiceTest {

    @Mock
    private TripShareTokenRepository tokenRepository;

    @Mock
    private RideRepository rideRepository;

    private TripShareService service;

    @BeforeEach
    void setUp() {
        service = new TripShareService(tokenRepository, rideRepository);
    }

    @Test
    void createShareTokenGeneratesTrackPath() {
        Ride ride = Ride.builder().id("ride-1").status(RideStatus.IN_PROGRESS).build();
        when(rideRepository.findById("ride-1")).thenReturn(Optional.of(ride));
        when(tokenRepository.save(any(TripShareToken.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = service.createShareToken("ride-1");

        assertTrue(res.active());
        assertTrue(res.sharePath().startsWith("/track/"));
    }

    @Test
    void getSharedTripStatusReturnsSafeFields() {
        TripShareToken token = TripShareToken.builder()
                .id("t-1")
                .rideId("ride-1")
                .token("tok-123")
                .expiresAt(LocalDateTime.now().plusHours(4))
                .active(true)
                .build();
        Ride ride = Ride.builder()
                .id("ride-1")
                .pickupAddress("Indiranagar")
                .destAddress("Airport")
                .status(RideStatus.IN_PROGRESS)
                .durationMinutes(35)
                .vehicleCategory(VehicleCategory.CAB)
                .build();
        when(tokenRepository.findByToken("tok-123")).thenReturn(Optional.of(token));
        when(rideRepository.findById("ride-1")).thenReturn(Optional.of(ride));

        var status = service.getSharedTripStatus("tok-123");

        assertEquals("Indiranagar", status.pickupAddress());
        assertEquals(RideStatus.IN_PROGRESS, status.status());
        assertEquals(35, status.etaMinutes());
    }

    @Test
    void getSharedTripStatusRejectsExpiredToken() {
        TripShareToken token = TripShareToken.builder()
                .id("t-1")
                .rideId("ride-1")
                .token("expired-tok")
                .expiresAt(LocalDateTime.now().minusMinutes(5))
                .active(true)
                .build();
        when(tokenRepository.findByToken("expired-tok")).thenReturn(Optional.of(token));

        assertThrows(BadRequestException.class, () -> service.getSharedTripStatus("expired-tok"));
    }

    @Test
    void getSharedTripStatusThrowsForUnknownToken() {
        when(tokenRepository.findByToken("unknown")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getSharedTripStatus("unknown"));
    }
}

