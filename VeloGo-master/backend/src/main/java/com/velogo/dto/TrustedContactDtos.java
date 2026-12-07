package com.velogo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class TrustedContactDtos {

    private TrustedContactDtos() {
    }

    public record CreateRequest(
            @NotBlank(message = "User ID is required")
            @Size(max = 36)
            String userId,

            @NotBlank(message = "Contact name is required")
            @Size(max = 120)
            String name,

            @NotBlank(message = "Phone number is required")
            @Size(max = 20)
            String phone,

            @NotBlank(message = "Relationship is required")
            @Size(max = 60)
            String relationship,

            boolean isPrimary
    ) {
    }

    public record UpdateRequest(
            @Size(max = 120)
            String name,

            @Size(max = 20)
            String phone,

            @Size(max = 60)
            String relationship,

            Boolean isPrimary
    ) {
    }

    public record TrustedContactResponse(
            String id,
            String userId,
            String name,
            String phone,
            String relationship,
            boolean isPrimary
    ) {
    }

    public record SosRequest(
            @NotBlank(message = "User ID is required")
            @Size(max = 36)
            String userId,

            @Size(max = 300)
            String location,

            @Size(max = 500)
            String message
    ) {
    }

    public record SosAlertResponse(
            String alertId,
            String userId,
            String location,
            String message,
            int notifiedCount,
            List<TrustedContactResponse> notifiedContacts,
            LocalDateTime triggeredAt
    ) {
    }
}

