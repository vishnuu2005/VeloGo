package com.velogo.service;

import com.velogo.domain.TrustedContact;
import com.velogo.dto.TrustedContactDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.exception.ResourceNotFoundException;
import com.velogo.repository.TrustedContactRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TrustedContactService {

    public static final int MAX_CONTACTS_PER_USER = 5;
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?[0-9]{10,15}$");

    private final TrustedContactRepository trustedContactRepository;

    @Transactional
    public TrustedContactDtos.TrustedContactResponse create(TrustedContactDtos.CreateRequest request) {
        String userId = request.userId().trim();
        long currentCount = trustedContactRepository.countByUserId(userId);
        if (currentCount >= MAX_CONTACTS_PER_USER) {
            throw new BadRequestException("Maximum of " + MAX_CONTACTS_PER_USER + " trusted contacts allowed per user.");
        }

        String normalizedPhone = normalizeAndValidatePhone(request.phone());
        if (trustedContactRepository.existsByUserIdAndPhone(userId, normalizedPhone)) {
            throw new BadRequestException("A trusted contact with this phone number already exists.");
        }

        if (request.isPrimary()) {
            clearPrimaryForUser(userId, null);
        }

        TrustedContact contact = TrustedContact.builder()
                .id(UUID.randomUUID().toString())
                .userId(userId)
                .name(request.name().trim())
                .phone(normalizedPhone)
                .relationship(request.relationship().trim())
                .isPrimary(request.isPrimary())
                .build();

        return toResponse(trustedContactRepository.save(contact));
    }

    public List<TrustedContactDtos.TrustedContactResponse> getByUserId(String userId) {
        return trustedContactRepository.findByUserIdOrderByIsPrimaryDescNameAsc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public TrustedContactDtos.TrustedContactResponse getById(String id) {
        return toResponse(findContactOrThrow(id));
    }

    @Transactional
    public TrustedContactDtos.TrustedContactResponse update(String id, TrustedContactDtos.UpdateRequest request) {
        TrustedContact contact = findContactOrThrow(id);

        if (request.name() != null && !request.name().isBlank()) {
            contact.setName(request.name().trim());
        }
        if (request.phone() != null && !request.phone().isBlank()) {
            contact.setPhone(normalizeAndValidatePhone(request.phone()));
        }
        if (request.relationship() != null && !request.relationship().isBlank()) {
            contact.setRelationship(request.relationship().trim());
        }
        if (request.isPrimary() != null) {
            if (request.isPrimary()) {
                clearPrimaryForUser(contact.getUserId(), contact.getId());
            }
            contact.setPrimary(request.isPrimary());
        }

        return toResponse(trustedContactRepository.save(contact));
    }

    @Transactional
    public void delete(String id) {
        TrustedContact contact = findContactOrThrow(id);
        trustedContactRepository.delete(contact);
    }

    public TrustedContactDtos.SosAlertResponse triggerSos(TrustedContactDtos.SosRequest request) {
        String userId = request.userId().trim();
        List<TrustedContact> contacts = trustedContactRepository.findByUserIdOrderByIsPrimaryDescNameAsc(userId);
        if (contacts.isEmpty()) {
            throw new BadRequestException("No trusted contacts configured for SOS alert.");
        }

        String location = (request.location() == null || request.location().isBlank())
                ? "Location unavailable"
                : request.location().trim();
        String message = (request.message() == null || request.message().isBlank())
                ? "Emergency SOS triggered by VeloGo rider."
                : request.message().trim();

        List<TrustedContactDtos.TrustedContactResponse> notified = contacts.stream()
                .map(this::toResponse)
                .toList();

        String alertId = UUID.randomUUID().toString();
        LocalDateTime triggeredAt = LocalDateTime.now();

        log.warn("SOS ALERT [{}] triggered by user={} at location='{}' notifying {} contact(s): {}",
                alertId, userId, location, notified.size(),
                contacts.stream().map(c -> c.getName() + "(" + c.getPhone() + ")").toList());

        return new TrustedContactDtos.SosAlertResponse(
                alertId,
                userId,
                location,
                message,
                notified.size(),
                notified,
                triggeredAt
        );
    }

    private TrustedContact findContactOrThrow(String id) {
        return trustedContactRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Trusted contact not found with id: " + id));
    }

    private void clearPrimaryForUser(String userId, String excludeId) {
        List<TrustedContact> existing = trustedContactRepository.findByUserId(userId);
        for (TrustedContact item : existing) {
            if (item.isPrimary() && (excludeId == null || !item.getId().equals(excludeId))) {
                item.setPrimary(false);
                trustedContactRepository.save(item);
            }
        }
    }

    private String normalizeAndValidatePhone(String rawPhone) {
        String normalized = rawPhone == null ? "" : rawPhone.replaceAll("[\\s\\-()]", "");
        if (!PHONE_PATTERN.matcher(normalized).matches()) {
            throw new BadRequestException("Invalid phone number format. Use 10-15 digits with optional leading +.");
        }
        return normalized;
    }

    private TrustedContactDtos.TrustedContactResponse toResponse(TrustedContact contact) {
        return new TrustedContactDtos.TrustedContactResponse(
                contact.getId(),
                contact.getUserId(),
                contact.getName(),
                contact.getPhone(),
                contact.getRelationship(),
                contact.isPrimary()
        );
    }
}

