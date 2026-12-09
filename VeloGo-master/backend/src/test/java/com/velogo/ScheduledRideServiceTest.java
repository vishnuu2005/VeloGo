package com.velogo;

import com.velogo.domain.ScheduledRide;
import com.velogo.domain.enums.ScheduledRideStatus;
import com.velogo.dto.ScheduledRideDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.exception.ResourceNotFoundException;
import com.velogo.repository.ScheduledRideRepository;
import com.velogo.service.ScheduledRideService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScheduledRideServiceTest {

    @Mock
    private ScheduledRideRepository repository;

    private ScheduledRideService service;

    @BeforeEach
    void setUp() {
        service = new ScheduledRideService(repository);
    }

    @Test
    void createSchedulesRideForFutureTime() {
        LocalDateTime future = LocalDateTime.now().plusHours(2);
        when(repository.existsByUserIdAndStatusAndScheduledTimeBetween(
                eq("u-cust-001"), eq(ScheduledRideStatus.SCHEDULED), any(), any()))
                .thenReturn(false);
        when(repository.save(any(ScheduledRide.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = service.create(new ScheduledRideDtos.CreateRequest(
                "u-cust-001", "Indiranagar Metro", "Kempegowda Airport", future
        ));

        assertNotNull(response.id());
        assertEquals("u-cust-001", response.userId());
        assertEquals(ScheduledRideStatus.SCHEDULED, response.status());
        verify(repository).save(any(ScheduledRide.class));
    }

    @Test
    void createRejectsPastScheduledTime() {
        LocalDateTime past = LocalDateTime.now().minusMinutes(10);

        assertThrows(BadRequestException.class, () -> service.create(
                new ScheduledRideDtos.CreateRequest("u-cust-001", "MG Road", "Koramangala", past)
        ));
        verify(repository, never()).save(any());
    }

    @Test
    void createRejectsConflictingSlotForSameUser() {
        LocalDateTime future = LocalDateTime.now().plusHours(3);
        when(repository.existsByUserIdAndStatusAndScheduledTimeBetween(
                eq("u-cust-001"), eq(ScheduledRideStatus.SCHEDULED), any(), any()))
                .thenReturn(true);

        assertThrows(BadRequestException.class, () -> service.create(
                new ScheduledRideDtos.CreateRequest("u-cust-001", "MG Road", "Whitefield", future)
        ));
        verify(repository, never()).save(any());
    }

    @Test
    void getByUserIdReturnsRidesInOrder() {
        ScheduledRide ride = ScheduledRide.builder()
                .id("sr-1")
                .userId("u-cust-001")
                .pickupLocation("HSR Layout")
                .dropLocation("Electronic City")
                .scheduledTime(LocalDateTime.now().plusHours(4))
                .status(ScheduledRideStatus.SCHEDULED)
                .createdAt(LocalDateTime.now())
                .build();
        when(repository.findByUserIdOrderByScheduledTimeAsc("u-cust-001"))
                .thenReturn(List.of(ride));

        var results = service.getByUserId("u-cust-001");

        assertEquals(1, results.size());
        assertEquals("sr-1", results.get(0).id());
    }

    @Test
    void cancelUpdatesStatusToCancelled() {
        ScheduledRide ride = ScheduledRide.builder()
                .id("sr-1")
                .userId("u-cust-001")
                .pickupLocation("HSR Layout")
                .dropLocation("Airport")
                .scheduledTime(LocalDateTime.now().plusHours(5))
                .status(ScheduledRideStatus.SCHEDULED)
                .createdAt(LocalDateTime.now())
                .build();
        when(repository.findById("sr-1")).thenReturn(Optional.of(ride));
        when(repository.save(any(ScheduledRide.class))).thenAnswer(inv -> inv.getArgument(0));

        var cancelled = service.cancel("sr-1");

        assertEquals(ScheduledRideStatus.CANCELLED, cancelled.status());
    }

    @Test
    void deleteThrowsWhenNotFound() {
        when(repository.findById("missing")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.delete("missing"));
    }

    @Test
    void createSchedulesNearFutureRideWithoutFifteenMinuteAdvanceRestriction() {
        LocalDateTime soon = LocalDateTime.now().plusMinutes(5);
        when(repository.existsByUserIdAndStatusAndScheduledTimeBetween(
                eq("u-cust-001"), eq(ScheduledRideStatus.SCHEDULED), any(), any()))
                .thenReturn(false);
        when(repository.save(any(ScheduledRide.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = service.create(new ScheduledRideDtos.CreateRequest(
                "u-cust-001", "  Indiranagar Metro ", " Koramangala 4th Block  ", soon
        ));

        assertEquals("Indiranagar Metro", response.pickupLocation());
        assertEquals("Koramangala 4th Block", response.dropLocation());
        verify(repository).save(any(ScheduledRide.class));
    }

    @Test
    void createRejectsIdenticalLocationsIgnoringCaseAndWhitespace() {
        LocalDateTime future = LocalDateTime.now().plusHours(2);

        assertThrows(BadRequestException.class, () -> service.create(
                new ScheduledRideDtos.CreateRequest("u-cust-001", "MG Road", "MG Road", future)
        ));
        assertThrows(BadRequestException.class, () -> service.create(
                new ScheduledRideDtos.CreateRequest("u-cust-001", "MG Road", "mg road", future)
        ));
        assertThrows(BadRequestException.class, () -> service.create(
                new ScheduledRideDtos.CreateRequest("u-cust-001", "  Indiranagar  ", "indiranagar", future)
        ));
        verify(repository, never()).save(any());
    }

    @Test
    void createRejectsNullOrBlankLocations() {
        LocalDateTime future = LocalDateTime.now().plusHours(2);

        assertThrows(BadRequestException.class, () -> service.create(
                new ScheduledRideDtos.CreateRequest("u-cust-001", null, "Koramangala", future)
        ));
        assertThrows(BadRequestException.class, () -> service.create(
                new ScheduledRideDtos.CreateRequest("u-cust-001", "   ", "Koramangala", future)
        ));
        assertThrows(BadRequestException.class, () -> service.create(
                new ScheduledRideDtos.CreateRequest("u-cust-001", "MG Road", null, future)
        ));
        assertThrows(BadRequestException.class, () -> service.create(
                new ScheduledRideDtos.CreateRequest("u-cust-001", "MG Road", "   ", future)
        ));
        verify(repository, never()).save(any());
    }

    @Test
    void updateAllowsPartialDistinctLocationAndNearFutureTimeUpdates() {
        LocalDateTime soon = LocalDateTime.now().plusMinutes(5);
        ScheduledRide ride = ScheduledRide.builder()
                .id("sr-1")
                .userId("u-cust-001")
                .pickupLocation("HSR Layout")
                .dropLocation("Electronic City")
                .scheduledTime(LocalDateTime.now().plusHours(2))
                .status(ScheduledRideStatus.SCHEDULED)
                .createdAt(LocalDateTime.now())
                .build();
        when(repository.findById("sr-1")).thenReturn(Optional.of(ride));
        when(repository.existsByUserIdAndStatusAndScheduledTimeBetweenAndIdNot(
                eq("u-cust-001"), eq(ScheduledRideStatus.SCHEDULED), any(), any(), eq("sr-1")))
                .thenReturn(false);
        when(repository.save(any(ScheduledRide.class))).thenAnswer(inv -> inv.getArgument(0));

        var updated = service.update("sr-1", new ScheduledRideDtos.UpdateRequest(
                "  Indiranagar Phase 2  ", null, soon
        ));

        assertEquals("Indiranagar Phase 2", updated.pickupLocation());
        assertEquals("Electronic City", updated.dropLocation());
        assertEquals(soon, updated.scheduledTime());
        verify(repository).save(ride);
    }

    @Test
    void updateRejectsPartialPickupMatchingExistingDropIgnoringCaseAndWhitespace() {
        ScheduledRide ride = ScheduledRide.builder()
                .id("sr-1")
                .userId("u-cust-001")
                .pickupLocation("MG Road")
                .dropLocation("Koramangala")
                .scheduledTime(LocalDateTime.now().plusHours(2))
                .status(ScheduledRideStatus.SCHEDULED)
                .createdAt(LocalDateTime.now())
                .build();
        when(repository.findById("sr-1")).thenReturn(Optional.of(ride));

        assertThrows(BadRequestException.class, () -> service.update(
                "sr-1", new ScheduledRideDtos.UpdateRequest("  koramangala ", null, null)
        ));
        verify(repository, never()).save(any());
    }

    @Test
    void updateRejectsPartialDropMatchingExistingPickupIgnoringCaseAndWhitespace() {
        ScheduledRide ride = ScheduledRide.builder()
                .id("sr-1")
                .userId("u-cust-001")
                .pickupLocation("MG Road")
                .dropLocation("Koramangala")
                .scheduledTime(LocalDateTime.now().plusHours(2))
                .status(ScheduledRideStatus.SCHEDULED)
                .createdAt(LocalDateTime.now())
                .build();
        when(repository.findById("sr-1")).thenReturn(Optional.of(ride));

        assertThrows(BadRequestException.class, () -> service.update(
                "sr-1", new ScheduledRideDtos.UpdateRequest(null, "  mg road  ", null)
        ));
        verify(repository, never()).save(any());
    }

    @Test
    void updateRejectsBothLocationsMatchingIgnoringCaseAndWhitespace() {
        ScheduledRide ride = ScheduledRide.builder()
                .id("sr-1")
                .userId("u-cust-001")
                .pickupLocation("MG Road")
                .dropLocation("Koramangala")
                .scheduledTime(LocalDateTime.now().plusHours(2))
                .status(ScheduledRideStatus.SCHEDULED)
                .createdAt(LocalDateTime.now())
                .build();
        when(repository.findById("sr-1")).thenReturn(Optional.of(ride));

        assertThrows(BadRequestException.class, () -> service.update(
                "sr-1", new ScheduledRideDtos.UpdateRequest("  HSR Layout ", "hsr layout  ", null)
        ));
        verify(repository, never()).save(any());
    }
}

