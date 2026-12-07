package com.velogo.dto;

import java.math.BigDecimal;
import java.util.List;

public final class TravelInsightsDtos {

    private TravelInsightsDtos() {
    }

    public record MonthlyStat(
            String month,
            long rideCount,
            BigDecimal spend
    ) {
    }

    public record UserInsightsResponse(
            String userId,
            long monthlyRideCount,
            BigDecimal totalSpend,
            String peakTravelDay,
            BigDecimal estimatedCo2SavedKg,
            List<MonthlyStat> monthlyBreakdown
    ) {
    }
}

