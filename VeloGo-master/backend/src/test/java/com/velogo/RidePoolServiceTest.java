package com.velogo;

import com.velogo.domain.RidePool;
import com.velogo.domain.enums.RidePoolStatus;
import com.velogo.dto.RidePoolDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.repository.RidePoolRepository;
import com.velogo.service.RidePoolService;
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
class RidePoolServiceTest {

    @Mock
    private RidePoolRepository repository;

    private RidePoolService service;

    @BeforeEach
    void setUp() {
        service = new RidePoolService(repository);
    }

    @Test
    void createRejectsPastDeparture() {
        assertThrows(BadRequestException.class, () -> service.create(
                new RidePoolDtos.CreatePoolRequest("HSR", "Whitefield", LocalDateTime.now().minusMinutes(10), 3)
        ));
    }

    @Test
    void joinDecrementsSeatsAndMarksFullAtZero() {
        RidePool pool = RidePool.builder()
                .id("pool-1")
                .originArea("HSR")
                .destinationArea("Whitefield")
                .departureTime(LocalDateTime.now().plusHours(2))
                .maxSeats(2)
                .availableSeats(1)
                .status(RidePoolStatus.OPEN)
                .build();
        when(repository.findById("pool-1")).thenReturn(Optional.of(pool));
        when(repository.save(any(RidePool.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = service.join("pool-1");

        assertEquals(0, res.availableSeats());
        assertEquals(RidePoolStatus.FULL, res.status());
    }

    @Test
    void leaveIncrementsSeatsAndReopensFullPool() {
        RidePool pool = RidePool.builder()
                .id("pool-1")
                .originArea("HSR")
                .destinationArea("Whitefield")
                .departureTime(LocalDateTime.now().plusHours(2))
                .maxSeats(2)
                .availableSeats(0)
                .status(RidePoolStatus.FULL)
                .build();
        when(repository.findById("pool-1")).thenReturn(Optional.of(pool));
        when(repository.save(any(RidePool.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = service.leave("pool-1");

        assertEquals(1, res.availableSeats());
        assertEquals(RidePoolStatus.OPEN, res.status());
    }

    @Test
    void createRejectsInvalidSeatsAndSameOriginDestination() {
        assertThrows(BadRequestException.class, () -> service.create(
                new RidePoolDtos.CreatePoolRequest("HSR", "Whitefield", LocalDateTime.now().plusHours(1), 0)
        ));
        assertThrows(BadRequestException.class, () -> service.create(
                new RidePoolDtos.CreatePoolRequest("HSR", "Whitefield", LocalDateTime.now().plusHours(1), 8)
        ));
        assertThrows(BadRequestException.class, () -> service.create(
                new RidePoolDtos.CreatePoolRequest("HSR", "hsr", LocalDateTime.now().plusHours(1), 3)
        ));
    }

    @Test
    void joinRejectsDepartedPool() {
        RidePool departed = RidePool.builder()
                .id("pool-2")
                .originArea("HSR")
                .destinationArea("Whitefield")
                .departureTime(LocalDateTime.now().minusMinutes(5))
                .maxSeats(3)
                .availableSeats(2)
                .status(RidePoolStatus.OPEN)
                .build();
        when(repository.findById("pool-2")).thenReturn(Optional.of(departed));

        assertThrows(BadRequestException.class, () -> service.join("pool-2"));
    }
}

