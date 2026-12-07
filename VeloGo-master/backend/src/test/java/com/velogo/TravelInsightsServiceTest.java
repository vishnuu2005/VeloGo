package com.velogo;

import com.velogo.domain.Ride;
import com.velogo.domain.enums.RideStatus;
import com.velogo.repository.RideRepository;
import com.velogo.service.TravelInsightsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TravelInsightsServiceTest {

    @Mock
    private RideRepository rideRepository;

    private TravelInsightsService service;

    @BeforeEach
    void setUp() {
        service = new TravelInsightsService(rideRepository);
    }

    @Test
    void computesSpendCo2AndPeakDayFromCompletedRides() {
        LocalDateTime now = LocalDateTime.now();
        Ride r1 = Ride.builder()
                .id("r-1")
                .status(RideStatus.COMPLETED)
                .finalFare(new BigDecimal("150.00"))
                .createdAt(now)
                .build();
        Ride r2 = Ride.builder()
                .id("r-2")
                .status(RideStatus.CANCELLED)
                .estimatedFare(new BigDecimal("200.00"))
                .createdAt(now)
                .build();
        when(rideRepository.findByCustomerIdOrderByCreatedAtDesc("u-cust-001")).thenReturn(List.of(r1, r2));

        var res = service.getUserInsights("u-cust-001");

        assertEquals(new BigDecimal("150.00"), res.totalSpend());
        assertEquals(new BigDecimal("1.85"), res.estimatedCo2SavedKg());
        assertEquals(1, res.monthlyBreakdown().size());
    }
}

