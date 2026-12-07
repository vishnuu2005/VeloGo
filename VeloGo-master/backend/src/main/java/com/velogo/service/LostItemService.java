package com.velogo.service;

import com.velogo.domain.LostItemReport;
import com.velogo.domain.enums.LostItemStatus;
import com.velogo.dto.LostItemDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.exception.ResourceNotFoundException;
import com.velogo.repository.LostItemReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LostItemService {

    private final LostItemReportRepository repository;

    @Transactional
    public LostItemDtos.LostItemResponse report(LostItemDtos.CreateRequest request) {
        LostItemReport report = LostItemReport.builder()
                .id(UUID.randomUUID().toString())
                .rideId(request.rideId() == null || request.rideId().isBlank() ? null : request.rideId().trim())
                .userId(request.userId().trim())
                .itemDescription(request.itemDescription().trim())
                .status(LostItemStatus.REPORTED)
                .createdAt(LocalDateTime.now())
                .build();
        return toResponse(repository.save(report));
    }

    public List<LostItemDtos.LostItemResponse> getByUserId(String userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public LostItemDtos.LostItemResponse updateStatus(String id, LostItemStatus nextStatus) {
        LostItemReport report = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Lost item report not found with id: " + id));

        LostItemStatus current = report.getStatus();
        boolean valid = (current == LostItemStatus.REPORTED && nextStatus == LostItemStatus.FOUND)
                || (current == LostItemStatus.FOUND && nextStatus == LostItemStatus.RETURNED);

        if (!valid) {
            throw new BadRequestException(
                    "Invalid status transition from " + current + " to " + nextStatus + ". Allowed: REPORTED -> FOUND -> RETURNED.");
        }

        report.setStatus(nextStatus);
        return toResponse(repository.save(report));
    }

    private LostItemDtos.LostItemResponse toResponse(LostItemReport report) {
        return new LostItemDtos.LostItemResponse(
                report.getId(),
                report.getRideId(),
                report.getUserId(),
                report.getItemDescription(),
                report.getStatus(),
                report.getCreatedAt()
        );
    }
}

