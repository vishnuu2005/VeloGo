package com.velogo;

import com.velogo.domain.TrustedContact;
import com.velogo.dto.TrustedContactDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.exception.ResourceNotFoundException;
import com.velogo.repository.TrustedContactRepository;
import com.velogo.service.TrustedContactService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrustedContactServiceTest {

    @Mock
    private TrustedContactRepository repository;

    private TrustedContactService service;

    @BeforeEach
    void setUp() {
        service = new TrustedContactService(repository);
    }

    @Test
    void createSavesValidContact() {
        when(repository.countByUserId("u-cust-001")).thenReturn(1L);
        when(repository.existsByUserIdAndPhone("u-cust-001", "+919876543210")).thenReturn(false);
        when(repository.save(any(TrustedContact.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = service.create(new TrustedContactDtos.CreateRequest(
                "u-cust-001", "Sunita Sharma", "+91 98765-43210", "Mother", true
        ));

        assertNotNull(res.id());
        assertEquals("+919876543210", res.phone());
        assertTrue(res.isPrimary());
        verify(repository).save(any(TrustedContact.class));
    }

    @Test
    void createRejectsWhenMaxFiveContactsReached() {
        when(repository.countByUserId("u-cust-001")).thenReturn(5L);

        assertThrows(BadRequestException.class, () -> service.create(
                new TrustedContactDtos.CreateRequest("u-cust-001", "Sixth Contact", "+919876543211", "Friend", false)
        ));
        verify(repository, never()).save(any());
    }

    @Test
    void createRejectsInvalidPhoneNumber() {
        when(repository.countByUserId("u-cust-001")).thenReturn(0L);

        assertThrows(BadRequestException.class, () -> service.create(
                new TrustedContactDtos.CreateRequest("u-cust-001", "Invalid", "123-abc", "Friend", false)
        ));
        verify(repository, never()).save(any());
    }

    @Test
    void triggerSosReturnsEmergencyPayload() {
        TrustedContact contact = TrustedContact.builder()
                .id("tc-1")
                .userId("u-cust-001")
                .name("Sunita Sharma")
                .phone("+919876543299")
                .relationship("Mother")
                .isPrimary(true)
                .build();
        when(repository.findByUserIdOrderByIsPrimaryDescNameAsc("u-cust-001")).thenReturn(List.of(contact));

        var sos = service.triggerSos(new TrustedContactDtos.SosRequest(
                "u-cust-001", "12.9716, 77.5946", "Need immediate help"
        ));

        assertNotNull(sos.alertId());
        assertEquals(1, sos.notifiedCount());
        assertEquals("Sunita Sharma", sos.notifiedContacts().get(0).name());
        assertEquals("12.9716, 77.5946", sos.location());
    }

    @Test
    void triggerSosThrowsWhenNoContactsConfigured() {
        when(repository.findByUserIdOrderByIsPrimaryDescNameAsc("u-cust-001")).thenReturn(List.of());

        assertThrows(BadRequestException.class, () -> service.triggerSos(
                new TrustedContactDtos.SosRequest("u-cust-001", "MG Road", "Help")
        ));
    }

    @Test
    void deleteThrowsWhenNotFound() {
        when(repository.findById("missing")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.delete("missing"));
    }
}

