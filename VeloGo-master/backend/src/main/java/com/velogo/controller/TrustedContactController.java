package com.velogo.controller;

import com.velogo.dto.TrustedContactDtos;
import com.velogo.service.TrustedContactService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trusted-contacts")
@RequiredArgsConstructor
@Tag(name = "Trusted Contacts", description = "Manage emergency contacts and trigger SOS alerts")
public class TrustedContactController {

    private final TrustedContactService trustedContactService;

    @PostMapping
    @Operation(summary = "Add a trusted contact (max 5 per user)")
    public ResponseEntity<TrustedContactDtos.TrustedContactResponse> create(
            @Valid @RequestBody TrustedContactDtos.CreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(trustedContactService.create(request));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "List all trusted contacts for a user")
    public ResponseEntity<List<TrustedContactDtos.TrustedContactResponse>> getByUserId(
            @PathVariable String userId
    ) {
        return ResponseEntity.ok(trustedContactService.getByUserId(userId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a trusted contact by ID")
    public ResponseEntity<TrustedContactDtos.TrustedContactResponse> getById(
            @PathVariable String id
    ) {
        return ResponseEntity.ok(trustedContactService.getById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a trusted contact")
    public ResponseEntity<TrustedContactDtos.TrustedContactResponse> update(
            @PathVariable String id,
            @Valid @RequestBody TrustedContactDtos.UpdateRequest request
    ) {
        return ResponseEntity.ok(trustedContactService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a trusted contact")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        trustedContactService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/sos")
    @Operation(summary = "Trigger an emergency SOS alert for the user's trusted contacts")
    public ResponseEntity<TrustedContactDtos.SosAlertResponse> triggerSos(
            @Valid @RequestBody TrustedContactDtos.SosRequest request
    ) {
        return ResponseEntity.ok(trustedContactService.triggerSos(request));
    }
}

