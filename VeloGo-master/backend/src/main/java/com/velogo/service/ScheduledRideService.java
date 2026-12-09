package com.velogo.service;

import com.velogo.domain.ScheduledRide;
import com.velogo.domain.enums.ScheduledRideStatus;
import com.velogo.dto.ScheduledRideDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.exception.ResourceNotFoundException;
import com.velogo.repository.ScheduledRideRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ScheduledRideService {

    private static final long SLOT_CONFLICT_WINDOW_MINUTES = 30;

    private final ScheduledRideRepository scheduledRideRepository;

    @Transactional
    public ScheduledRideDtos.ScheduledRideResponse create(ScheduledRideDtos.CreateRequest request) {
        String pickup = normalizeRequiredLocation(request.pickupLocation(), "Pickup location is required.");
        String drop = normalizeRequiredLocation(request.dropLocation(), "Drop location is required.");
        validateDistinctLocations(pickup, drop);
        validateFutureTime(request.scheduledTime());
        validateNoConflictingSlot(request.userId(), request.scheduledTime(), null);

        ScheduledRide ride = ScheduledRide.builder()
                .id(UUID.randomUUID().toString())
                .userId(request.userId().trim())
                .pickupLocation(pickup)
                .dropLocation(drop)
                .scheduledTime(request.scheduledTime())
                .status(ScheduledRideStatus.SCHEDULED)
                .createdAt(LocalDateTime.now())
                .build();

        return toResponse(scheduledRideRepository.save(ride));
    }

    public ScheduledRideDtos.ScheduledRideResponse getById(String id) {
        return toResponse(findRideOrThrow(id));
    }

    public List<ScheduledRideDtos.ScheduledRideResponse> getByUserId(String userId) {
        return scheduledRideRepository.findByUserIdOrderByScheduledTimeAsc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ScheduledRideDtos.ScheduledRideResponse update(String id, ScheduledRideDtos.UpdateRequest request) {
        ScheduledRide ride = findRideOrThrow(id);
        if (ride.getStatus() != ScheduledRideStatus.SCHEDULED) {
            throw new BadRequestException("Only SCHEDULED rides can be updated.");
        }

        String nextPickup = hasText(request.pickupLocation())
                ? request.pickupLocation().trim()
                : ride.getPickupLocation();
        String nextDrop = hasText(request.dropLocation())
                ? request.dropLocation().trim()
                : ride.getDropLocation();
        validateDistinctLocations(nextPickup, nextDrop);

        if (hasText(request.pickupLocation())) {
            ride.setPickupLocation(nextPickup);
        }
        if (hasText(request.dropLocation())) {
            ride.setDropLocation(nextDrop);
        }
        if (request.scheduledTime() != null) {
            validateFutureTime(request.scheduledTime());
            validateNoConflictingSlot(ride.getUserId(), request.scheduledTime(), ride.getId());
            ride.setScheduledTime(request.scheduledTime());
        }

        return toResponse(scheduledRideRepository.save(ride));
    }

    @Transactional
    public ScheduledRideDtos.ScheduledRideResponse cancel(String id) {
        ScheduledRide ride = findRideOrThrow(id);
        if (ride.getStatus() == ScheduledRideStatus.CANCELLED) {
            throw new BadRequestException("Scheduled ride is already cancelled.");
        }
        if (ride.getStatus() == ScheduledRideStatus.COMPLETED) {
            throw new BadRequestException("Completed scheduled ride cannot be cancelled.");
        }

        ride.setStatus(ScheduledRideStatus.CANCELLED);
        return toResponse(scheduledRideRepository.save(ride));
    }

    @Transactional
    public void delete(String id) {
        ScheduledRide ride = findRideOrThrow(id);
        scheduledRideRepository.delete(ride);
    }

    private ScheduledRide findRideOrThrow(String id) {
        return scheduledRideRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Scheduled ride not found with id: " + id));
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String normalizeRequiredLocation(String location, String errorMessage) {
        if (!hasText(location)) {
            throw new BadRequestException(errorMessage);
        }
        return location.trim();
    }

    private void validateDistinctLocations(String pickupLocation, String dropLocation) {
        if (!hasText(pickupLocation) || !hasText(dropLocation)) {
            throw new BadRequestException("Pickup and drop locations are required.");
        }
        if (pickupLocation.trim().equalsIgnoreCase(dropLocation.trim())) {
            throw new BadRequestException("Pickup and drop locations must be different.");
        }
    }

    private void validateFutureTime(LocalDateTime scheduledTime) {
        if (scheduledTime == null || !scheduledTime.isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Scheduled time must be in the future.");
        }
    }

    private void validateNoConflictingSlot(String userId, LocalDateTime scheduledTime, String excludeId) {
        LocalDateTime windowStart = scheduledTime.minusMinutes(SLOT_CONFLICT_WINDOW_MINUTES);
        LocalDateTime windowEnd = scheduledTime.plusMinutes(SLOT_CONFLICT_WINDOW_MINUTES);

        boolean conflict = excludeId == null
                ? scheduledRideRepository.existsByUserIdAndStatusAndScheduledTimeBetween(
                        userId, ScheduledRideStatus.SCHEDULED, windowStart, windowEnd)
                : scheduledRideRepository.existsByUserIdAndStatusAndScheduledTimeBetweenAndIdNot(
                        userId, ScheduledRideStatus.SCHEDULED, windowStart, windowEnd, excludeId);

        if (conflict) {
            throw new BadRequestException(
                    "User already has a scheduled ride within " + SLOT_CONFLICT_WINDOW_MINUTES + " minutes of this time slot.");
        }
    }

    private ScheduledRideDtos.ScheduledRideResponse toResponse(ScheduledRide ride) {
        return new ScheduledRideDtos.ScheduledRideResponse(
                ride.getId(),
                ride.getUserId(),
                ride.getPickupLocation(),
                ride.getDropLocation(),
                ride.getScheduledTime(),
                ride.getStatus(),
                ride.getCreatedAt()
        );
    }
}

