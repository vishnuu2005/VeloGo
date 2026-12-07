package com.velogo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class RideReviewDtos {

    private RideReviewDtos() {
    }

    public record CreateReviewRequest(
            @NotBlank(message = "Ride ID is required")
            @Size(max = 36)
            String rideId,

            @NotBlank(message = "Driver ID is required")
            @Size(max = 36)
            String driverId,

            @NotBlank(message = "Rider ID is required")
            @Size(max = 36)
            String riderId,

            @NotNull(message = "Rating is required")
            @Min(1)
            @Max(5)
            Integer rating,

            List<String> tags,

            @Size(max = 1000)
            String comment
    ) {
    }

    public record ReviewResponse(
            String id,
            String rideId,
            String driverId,
            String riderId,
            Integer rating,
            List<String> tags,
            String comment,
            LocalDateTime createdAt
    ) {
    }

    public record DriverRatingSummaryResponse(
            String driverId,
            double averageRating,
            long totalReviews,
            List<ReviewResponse> recentReviews
    ) {
    }
}

