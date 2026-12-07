package com.velogo.service;

import com.velogo.domain.Ride;
import com.velogo.domain.enums.RideStatus;
import com.velogo.dto.TravelInsightsDtos;
import com.velogo.repository.RideRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TravelInsightsService {

    private static final BigDecimal CO2_KG_PER_RIDE = new BigDecimal("1.85");

    private final RideRepository rideRepository;

    public TravelInsightsDtos.UserInsightsResponse getUserInsights(String userId) {
        List<Ride> completed = rideRepository.findByCustomerIdOrderByCreatedAtDesc(userId)
                .stream()
                .filter(r -> r.getStatus() == RideStatus.COMPLETED)
                .toList();

        YearMonth currentMonth = YearMonth.now();
        long monthlyRideCount = completed.stream()
                .filter(r -> r.getCreatedAt() != null && YearMonth.from(r.getCreatedAt()).equals(currentMonth))
                .count();

        BigDecimal totalSpend = completed.stream()
                .map(r -> r.getFinalFare() != null ? r.getFinalFare() : r.getEstimatedFare())
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        Map<DayOfWeek, Long> dayCounts = new EnumMap<>(DayOfWeek.class);
        Map<String, List<Ride>> byMonth = new TreeMap<>();
        for (Ride r : completed) {
            if (r.getCreatedAt() != null) {
                dayCounts.merge(r.getCreatedAt().getDayOfWeek(), 1L, Long::sum);
                String key = YearMonth.from(r.getCreatedAt()).toString();
                byMonth.computeIfAbsent(key, k -> new ArrayList<>()).add(r);
            }
        }

        String peakTravelDay = dayCounts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(e -> e.getKey().getDisplayName(TextStyle.FULL, Locale.ENGLISH))
                .orElse("N/A");

        BigDecimal co2Saved = CO2_KG_PER_RIDE.multiply(BigDecimal.valueOf(completed.size()))
                .setScale(2, RoundingMode.HALF_UP);

        List<TravelInsightsDtos.MonthlyStat> breakdown = byMonth.entrySet().stream()
                .map(e -> new TravelInsightsDtos.MonthlyStat(
                        e.getKey(),
                        e.getValue().size(),
                        e.getValue().stream()
                                .map(r -> r.getFinalFare() != null ? r.getFinalFare() : r.getEstimatedFare())
                                .filter(Objects::nonNull)
                                .reduce(BigDecimal.ZERO, BigDecimal::add)
                                .setScale(2, RoundingMode.HALF_UP)
                ))
                .toList();

        return new TravelInsightsDtos.UserInsightsResponse(
                userId,
                monthlyRideCount,
                totalSpend,
                peakTravelDay,
                co2Saved,
                breakdown
        );
    }
}

