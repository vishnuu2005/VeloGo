package com.velogo.controller;

import com.velogo.dto.RidePoolDtos;
import com.velogo.service.RidePoolService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pools")
@RequiredArgsConstructor
@Tag(name = "Ride Pooling", description = "Discover, create, join, and leave shared ride pools")
public class RidePoolController {

    private final RidePoolService ridePoolService;

    @GetMapping
    @Operation(summary = "List open ride pools filtered by origin and destination")
    public ResponseEntity<List<RidePoolDtos.RidePoolResponse>> listOpenPools(
            @RequestParam(required = false) String origin,
            @RequestParam(required = false) String destination
    ) {
        return ResponseEntity.ok(ridePoolService.listOpenPools(origin, destination));
    }

    @PostMapping
    @Operation(summary = "Create a new ride pool")
    public ResponseEntity<RidePoolDtos.RidePoolResponse> create(
            @Valid @RequestBody RidePoolDtos.CreatePoolRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ridePoolService.create(request));
    }

    @PostMapping("/{id}/join")
    @Operation(summary = "Join an open ride pool")
    public ResponseEntity<RidePoolDtos.RidePoolResponse> join(@PathVariable String id) {
        return ResponseEntity.ok(ridePoolService.join(id));
    }

    @PostMapping("/{id}/leave")
    @Operation(summary = "Leave a ride pool and release a seat")
    public ResponseEntity<RidePoolDtos.RidePoolResponse> leave(@PathVariable String id) {
        return ResponseEntity.ok(ridePoolService.leave(id));
    }
}
