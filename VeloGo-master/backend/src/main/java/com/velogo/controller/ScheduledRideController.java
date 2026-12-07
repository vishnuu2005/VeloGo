package com.velogo.controller;

import com.velogo.dto.ScheduledRideDtos;
import com.velogo.service.ScheduledRideService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/scheduled-rides")
@RequiredArgsConstructor
@Tag(name = "Scheduled Rides", description = "Schedule, list, cancel, and delete future rides")
public class ScheduledRideController {

    private final ScheduledRideService scheduledRideService;

    @PostMapping
    @Operation(summary = "Schedule a new ride for a future time slot")
    public ResponseEntity<ScheduledRideDtos.ScheduledRideResponse> create(
            @Valid @RequestBody ScheduledRideDtos.CreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(scheduledRideService.create(request));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get all scheduled rides for a user")
    public ResponseEntity<List<ScheduledRideDtos.ScheduledRideResponse>> getByUserId(
            @PathVariable String userId
    ) {
        return ResponseEntity.ok(scheduledRideService.getByUserId(userId));
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancel a scheduled ride")
    public ResponseEntity<ScheduledRideDtos.ScheduledRideResponse> cancel(
            @PathVariable String id
    ) {
        return ResponseEntity.ok(scheduledRideService.cancel(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a scheduled ride")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        scheduledRideService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

