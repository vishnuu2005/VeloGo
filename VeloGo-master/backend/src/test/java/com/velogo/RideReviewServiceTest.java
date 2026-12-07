package com.velogo;

import com.velogo.domain.RideReview;
import com.velogo.dto.RideReviewDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.repository.RideReviewRepository;
import com.velogo.service.RideReviewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RideReviewServiceTest {

    @Mock
    private RideReviewRepository repository;

    private RideReviewService service;

    @BeforeEach
    void setUp() {
        service = new RideReviewService(repository);
    }

    @Test
    void submitReviewSavesNewReview() {
        when(repository.existsByRideId("ride-1")).thenReturn(false);
        when(repository.save(any(RideReview.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = service.submitReview(new RideReviewDtos.CreateReviewRequest(
                "ride-1", "driver-1", "rider-1", 5, List.of("Clean Car", "On Time"), "Great ride"
        ));

        assertNotNull(res.id());
        assertEquals(5, res.rating());
        assertEquals(2, res.tags().size());
    }

    @Test
    void submitReviewRejectsDuplicateForSameRide() {
        when(repository.existsByRideId("ride-1")).thenReturn(true);

        assertThrows(BadRequestException.class, () -> service.submitReview(
                new RideReviewDtos.CreateReviewRequest("ride-1", "driver-1", "rider-1", 4, List.of(), null)
        ));
        verify(repository, never()).save(any());
    }

    @Test
    void getDriverSummaryReturnsAverageAndCount() {
        RideReview review = RideReview.builder()
                .id("rev-1")
                .rideId("ride-1")
                .driverId("driver-1")
                .riderId("rider-1")
                .rating(5)
                .tags("Safe Driving")
                .createdAt(LocalDateTime.now())
                .build();
        when(repository.findAverageRatingByDriverId("driver-1")).thenReturn(4.75);
        when(repository.countByDriverId("driver-1")).thenReturn(4L);
        when(repository.findByDriverIdOrderByCreatedAtDesc("driver-1")).thenReturn(List.of(review));

        var summary = service.getDriverSummary("driver-1");

        assertEquals(4.75, summary.averageRating());
        assertEquals(4L, summary.totalReviews());
        assertEquals(1, summary.recentReviews().size());
    }
}

