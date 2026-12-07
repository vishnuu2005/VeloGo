package com.velogo.service;

import com.velogo.domain.Ride;
import com.velogo.domain.TripShareToken;
import com.velogo.dto.TripShareDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.exception.ResourceNotFoundException;
import com.velogo.repository.RideRepository;
import com.velogo.repository.TripShareTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TripShareService {

    private static final int TOKEN_TTL_HOURS = 12;

    private final TripShareTokenRepository tripShareTokenRepository;
    private final RideRepository rideRepository;

    @Transactional
    public TripShareDtos.ShareTokenResponse createShareToken(String rideId) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Ride not found with id: " + rideId));

        String token = UUID.randomUUID().toString();
        LocalDateTime expiresAt = LocalDateTime.now().plusHours(TOKEN_TTL_HOURS);

        TripShareToken entity = TripShareToken.builder()
                .id(UUID.randomUUID().toString())
                .rideId(ride.getId())
                .token(token)
                .expiresAt(expiresAt)
                .active(true)
                .build();

        tripShareTokenRepository.save(entity);
        return new TripShareDtos.ShareTokenResponse(
                ride.getId(),
                token,
                "/track/" + token,
                expiresAt,
                true
        );
    }

    public TripShareDtos.SharedTripStatusResponse getSharedTripStatus(String token) {
        TripShareToken shareToken = tripShareTokenRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Trip share link is invalid."));

        if (!shareToken.isActive() || shareToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("This trip share link has expired or is no longer active.");
        }

        Ride ride = rideRepository.findById(shareToken.getRideId())
                .orElseThrow(() -> new ResourceNotFoundException("Shared ride could not be found."));

        return new TripShareDtos.SharedTripStatusResponse(
                ride.getId(),
                ride.getPickupAddress(),
                ride.getDestAddress(),
                ride.getStatus(),
                ride.getDurationMinutes(),
                ride.getVehicleCategory(),
                shareToken.getExpiresAt()
        );
    }
}

