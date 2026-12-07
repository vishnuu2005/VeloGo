package com.velogo.service;

import com.velogo.domain.RideReview;
import com.velogo.dto.RideReviewDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.repository.RideReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RideReviewService {

    private final RideReviewRepository rideReviewRepository;

    @Transactional
    public RideReviewDtos.ReviewResponse submitReview(RideReviewDtos.CreateReviewRequest request) {
        if (rideReviewRepository.existsByRideId(request.rideId().trim())) {
            throw new BadRequestException("A review has already been submitted for this ride.");
        }

        String joinedTags = (request.tags() == null || request.tags().isEmpty())
                ? null
                : String.join(",", request.tags().stream().map(String::trim).filter(s -> !s.isBlank()).toList());

        RideReview review = RideReview.builder()
                .id(UUID.randomUUID().toString())
                .rideId(request.rideId().trim())
                .driverId(request.driverId().trim())
                .riderId(request.riderId().trim())
                .rating(request.rating())
                .tags(joinedTags)
                .comment(request.comment() == null || request.comment().isBlank() ? null : request.comment().trim())
                .createdAt(LocalDateTime.now())
                .build();

        return toResponse(rideReviewRepository.save(review));
    }

    public RideReviewDtos.DriverRatingSummaryResponse getDriverSummary(String driverId) {
        Double avg = rideReviewRepository.findAverageRatingByDriverId(driverId);
        long total = rideReviewRepository.countByDriverId(driverId);
        List<RideReviewDtos.ReviewResponse> recent = rideReviewRepository.findByDriverIdOrderByCreatedAtDesc(driverId)
                .stream()
                .limit(10)
                .map(this::toResponse)
                .toList();

        double roundedAvg = avg == null ? 0.0 : Math.round(avg * 100.0) / 100.0;
        return new RideReviewDtos.DriverRatingSummaryResponse(driverId, roundedAvg, total, recent);
    }

    private RideReviewDtos.ReviewResponse toResponse(RideReview review) {
        List<String> tagList = (review.getTags() == null || review.getTags().isBlank())
                ? List.of()
                : Arrays.stream(review.getTags().split(",")).map(String::trim).filter(s -> !s.isBlank()).toList();
        return new RideReviewDtos.ReviewResponse(
                review.getId(),
                review.getRideId(),
                review.getDriverId(),
                review.getRiderId(),
                review.getRating(),
                tagList,
                review.getComment(),
                review.getCreatedAt()
        );
    }
}

