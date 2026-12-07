package com.velogo.controller;

import com.velogo.dto.LostItemDtos;
import com.velogo.service.LostItemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/lost-items")
@RequiredArgsConstructor
@Tag(name = "Lost Items", description = "Report and track lost items from rides")
public class LostItemController {

    private final LostItemService lostItemService;

    @PostMapping
    @Operation(summary = "Report a lost item from a ride")
    public ResponseEntity<LostItemDtos.LostItemResponse> create(
            @Valid @RequestBody LostItemDtos.CreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(lostItemService.report(request));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get all lost item reports for a user")
    public ResponseEntity<List<LostItemDtos.LostItemResponse>> getByUserId(
            @PathVariable String userId
    ) {
        return ResponseEntity.ok(lostItemService.getByUserId(userId));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Advance lost item status (REPORTED -> FOUND -> RETURNED)")
    public ResponseEntity<LostItemDtos.LostItemResponse> updateStatus(
            @PathVariable String id,
            @Valid @RequestBody LostItemDtos.UpdateStatusRequest request
    ) {
        return ResponseEntity.ok(lostItemService.updateStatus(id, request.status()));
    }
}

