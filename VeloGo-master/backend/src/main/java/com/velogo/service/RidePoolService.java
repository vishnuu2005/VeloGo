package com.velogo.service;

import com.velogo.domain.RidePool;
import com.velogo.domain.enums.RidePoolStatus;
import com.velogo.dto.RidePoolDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.exception.ResourceNotFoundException;
import com.velogo.repository.RidePoolRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RidePoolService {

    private final RidePoolRepository ridePoolRepository;

    public List<RidePoolDtos.RidePoolResponse> listOpenPools(String origin, String destination) {
        String cleanOrigin = (origin == null || origin.isBlank()) ? null : origin.trim();
        String cleanDest = (destination == null || destination.isBlank()) ? null : destination.trim();
        return ridePoolRepository.findOpenPools(cleanOrigin, cleanDest)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public RidePoolDtos.RidePoolResponse create(RidePoolDtos.CreatePoolRequest request) {
        if (!request.departureTime().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Departure time must be in the future.");
        }
        if (request.maxSeats() == null || request.maxSeats() < 1 || request.maxSeats() > 6) {
            throw new BadRequestException("Max seats must be between 1 and 6.");
        }
        if (request.originArea().trim().equalsIgnoreCase(request.destinationArea().trim())) {
            throw new BadRequestException("Origin and destination areas must be different.");
        }

        RidePool pool = RidePool.builder()
                .id(UUID.randomUUID().toString())
                .originArea(request.originArea().trim())
                .destinationArea(request.destinationArea().trim())
                .departureTime(request.departureTime())
                .maxSeats(request.maxSeats())
                .availableSeats(request.maxSeats())
                .status(RidePoolStatus.OPEN)
                .build();

        return toResponse(ridePoolRepository.save(pool));
    }

    @Transactional
    public RidePoolDtos.RidePoolResponse join(String id) {
        RidePool pool = findPoolOrThrow(id);
        if (pool.getStatus() == RidePoolStatus.CLOSED) {
            throw new BadRequestException("This ride pool is closed.");
        }
        if (pool.getDepartureTime().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Cannot join a ride pool that has already departed.");
        }
        if (pool.getAvailableSeats() <= 0) {
            throw new BadRequestException("No seats available in this ride pool.");
        }

        int updatedSeats = pool.getAvailableSeats() - 1;
        pool.setAvailableSeats(updatedSeats);
        if (updatedSeats == 0) {
            pool.setStatus(RidePoolStatus.FULL);
        }

        return toResponse(ridePoolRepository.save(pool));
    }

    @Transactional
    public RidePoolDtos.RidePoolResponse leave(String id) {
        RidePool pool = findPoolOrThrow(id);
        if (pool.getStatus() == RidePoolStatus.CLOSED) {
            throw new BadRequestException("Cannot leave a closed ride pool.");
        }
        if (pool.getAvailableSeats() >= pool.getMaxSeats()) {
            throw new BadRequestException("All seats are already available in this ride pool.");
        }

        pool.setAvailableSeats(pool.getAvailableSeats() + 1);
        if (pool.getStatus() == RidePoolStatus.FULL) {
            pool.setStatus(RidePoolStatus.OPEN);
        }

        return toResponse(ridePoolRepository.save(pool));
    }

    private RidePool findPoolOrThrow(String id) {
        return ridePoolRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ride pool not found with id: " + id));
    }

    private RidePoolDtos.RidePoolResponse toResponse(RidePool pool) {
        return new RidePoolDtos.RidePoolResponse(
                pool.getId(),
                pool.getOriginArea(),
                pool.getDestinationArea(),
                pool.getDepartureTime(),
                pool.getMaxSeats(),
                pool.getAvailableSeats(),
                pool.getStatus()
        );
    }
}
