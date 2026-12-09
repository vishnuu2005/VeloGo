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
import static org.mockito.Mockito.*;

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
    void createAcceptsValidBoundariesAndTrimsAreas() {
        LocalDateTime nearFuture = LocalDateTime.now().plusMinutes(1);
        when(repository.save(any(RidePool.class))).thenAnswer(inv -> inv.getArgument(0));

        var minSeatsPool = service.create(new RidePoolDtos.CreatePoolRequest(
                "  HSR Layout ", " Whitefield  ", nearFuture, 1
        ));
        assertEquals("HSR Layout", minSeatsPool.originArea());
        assertEquals("Whitefield", minSeatsPool.destinationArea());
        assertEquals(1, minSeatsPool.maxSeats());
        assertEquals(1, minSeatsPool.availableSeats());
        assertEquals(RidePoolStatus.OPEN, minSeatsPool.status());

        var maxSeatsPool = service.create(new RidePoolDtos.CreatePoolRequest(
                "Indiranagar", "Airport", LocalDateTime.now().plusHours(2), 6
        ));
        assertEquals(6, maxSeatsPool.maxSeats());
        assertEquals(6, maxSeatsPool.availableSeats());
        verify(repository, times(2)).save(any(RidePool.class));
    }

    @Test
    void createRejectsNullRequestAndNullOrCurrentDeparture() {
        assertThrows(BadRequestException.class, () -> service.create(null));
        assertThrows(BadRequestException.class, () -> service.create(
                new RidePoolDtos.CreatePoolRequest("HSR", "Whitefield", null, 3)
        ));
        LocalDateTime now = LocalDateTime.now();
        assertThrows(BadRequestException.class, () -> service.create(
                new RidePoolDtos.CreatePoolRequest("HSR", "Whitefield", now, 3)
        ));
        verify(repository, never()).save(any());
    }

    @Test
    void createRejectsNullAndBlankAreas() {
        LocalDateTime future = LocalDateTime.now().plusHours(1);

        for (String invalidArea : new String[]{null, "", "   "}) {
            assertThrows(BadRequestException.class, () -> service.create(
                    new RidePoolDtos.CreatePoolRequest(invalidArea, "Whitefield", future, 3)
            ));
            assertThrows(BadRequestException.class, () -> service.create(
                    new RidePoolDtos.CreatePoolRequest("HSR", invalidArea, future, 3)
            ));
        }
        verify(repository, never()).save(any());
    }

    @Test
    void createRejectsIdenticalAreasIgnoringCaseAndWhitespace() {
        LocalDateTime future = LocalDateTime.now().plusHours(1);

        assertThrows(BadRequestException.class, () -> service.create(
                new RidePoolDtos.CreatePoolRequest("HSR", "HSR", future, 3)
        ));
        assertThrows(BadRequestException.class, () -> service.create(
                new RidePoolDtos.CreatePoolRequest("HSR", "hsr", future, 3)
        ));
        assertThrows(BadRequestException.class, () -> service.create(
                new RidePoolDtos.CreatePoolRequest("  Indiranagar  ", "indiranagar ", future, 3)
        ));
        verify(repository, never()).save(any());
    }

    @Test
    void createRejectsInvalidSeatCounts() {
        LocalDateTime future = LocalDateTime.now().plusHours(1);

        for (Integer invalidSeats : new Integer[]{null, 0, -1, 7}) {
            assertThrows(BadRequestException.class, () -> service.create(
                    new RidePoolDtos.CreatePoolRequest("HSR", "Whitefield", future, invalidSeats)
            ));
        }
        verify(repository, never()).save(any());
    }

    @Test
    void joinRejectsClosedFullNoSeatAndDepartedPools() {
        RidePool closedPool = RidePool.builder()
                .id("pool-closed")
                .originArea("HSR")
                .destinationArea("Whitefield")
                .departureTime(LocalDateTime.now().plusHours(1))
                .maxSeats(3)
                .availableSeats(2)
                .status(RidePoolStatus.CLOSED)
                .build();
        when(repository.findById("pool-closed")).thenReturn(Optional.of(closedPool));
        assertThrows(BadRequestException.class, () -> service.join("pool-closed"));

        RidePool fullPool = RidePool.builder()
                .id("pool-full")
                .originArea("HSR")
                .destinationArea("Whitefield")
                .departureTime(LocalDateTime.now().plusHours(1))
                .maxSeats(2)
                .availableSeats(0)
                .status(RidePoolStatus.FULL)
                .build();
        when(repository.findById("pool-full")).thenReturn(Optional.of(fullPool));
        assertThrows(BadRequestException.class, () -> service.join("pool-full"));

        RidePool openZeroSeats = RidePool.builder()
                .id("pool-zero")
                .originArea("HSR")
                .destinationArea("Whitefield")
                .departureTime(LocalDateTime.now().plusHours(1))
                .maxSeats(2)
                .availableSeats(0)
                .status(RidePoolStatus.OPEN)
                .build();
        when(repository.findById("pool-zero")).thenReturn(Optional.of(openZeroSeats));
        assertThrows(BadRequestException.class, () -> service.join("pool-zero"));

        RidePool departed = RidePool.builder()
                .id("pool-departed")
                .originArea("HSR")
                .destinationArea("Whitefield")
                .departureTime(LocalDateTime.now().minusMinutes(5))
                .maxSeats(3)
                .availableSeats(2)
                .status(RidePoolStatus.OPEN)
                .build();
        when(repository.findById("pool-departed")).thenReturn(Optional.of(departed));
        assertThrows(BadRequestException.class, () -> service.join("pool-departed"));

        RidePool departingNow = RidePool.builder()
                .id("pool-now")
                .originArea("HSR")
                .destinationArea("Whitefield")
                .departureTime(LocalDateTime.now())
                .maxSeats(3)
                .availableSeats(2)
                .status(RidePoolStatus.OPEN)
                .build();
        when(repository.findById("pool-now")).thenReturn(Optional.of(departingNow));
        assertThrows(BadRequestException.class, () -> service.join("pool-now"));

        verify(repository, never()).save(any());
    }

    @Test
    void leaveRejectsClosedPoolAndFullCapacityWithoutMutatingSeats() {
        RidePool closedPool = RidePool.builder()
                .id("pool-closed")
                .originArea("HSR")
                .destinationArea("Whitefield")
                .departureTime(LocalDateTime.now().plusHours(1))
                .maxSeats(3)
                .availableSeats(1)
                .status(RidePoolStatus.CLOSED)
                .build();
        when(repository.findById("pool-closed")).thenReturn(Optional.of(closedPool));

        assertThrows(BadRequestException.class, () -> service.leave("pool-closed"));
        assertEquals(1, closedPool.getAvailableSeats());

        RidePool emptyJoinedPool = RidePool.builder()
                .id("pool-max")
                .originArea("HSR")
                .destinationArea("Whitefield")
                .departureTime(LocalDateTime.now().plusHours(1))
                .maxSeats(3)
                .availableSeats(3)
                .status(RidePoolStatus.OPEN)
                .build();
        when(repository.findById("pool-max")).thenReturn(Optional.of(emptyJoinedPool));

        assertThrows(BadRequestException.class, () -> service.leave("pool-max"));
        assertEquals(3, emptyJoinedPool.getAvailableSeats());
        verify(repository, never()).save(any());
    }

    @Test
    void leaveAllowsPastDepartureOpenPoolPreservingExistingRule() {
        RidePool pastOpenPool = RidePool.builder()
                .id("pool-past")
                .originArea("HSR")
                .destinationArea("Whitefield")
                .departureTime(LocalDateTime.now().minusMinutes(5))
                .maxSeats(3)
                .availableSeats(1)
                .status(RidePoolStatus.OPEN)
                .build();
        when(repository.findById("pool-past")).thenReturn(Optional.of(pastOpenPool));
        when(repository.save(any(RidePool.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = service.leave("pool-past");

        assertEquals(2, res.availableSeats());
        assertEquals(RidePoolStatus.OPEN, res.status());
    }
}

