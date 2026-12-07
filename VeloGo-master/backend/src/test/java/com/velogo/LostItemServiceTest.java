package com.velogo;

import com.velogo.domain.LostItemReport;
import com.velogo.domain.enums.LostItemStatus;
import com.velogo.dto.LostItemDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.exception.ResourceNotFoundException;
import com.velogo.repository.LostItemReportRepository;
import com.velogo.service.LostItemService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LostItemServiceTest {

    @Mock
    private LostItemReportRepository repository;

    private LostItemService service;

    @BeforeEach
    void setUp() {
        service = new LostItemService(repository);
    }

    @Test
    void reportCreatesItemInReportedStatus() {
        when(repository.save(any(LostItemReport.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = service.report(new LostItemDtos.CreateRequest("ride-1", "u-cust-001", "Black backpack"));

        assertNotNull(res.id());
        assertEquals(LostItemStatus.REPORTED, res.status());
        assertEquals("Black backpack", res.itemDescription());
    }

    @Test
    void updateStatusAllowsValidTransitions() {
        LostItemReport report = LostItemReport.builder()
                .id("li-1")
                .userId("u-cust-001")
                .itemDescription("Keys")
                .status(LostItemStatus.REPORTED)
                .createdAt(LocalDateTime.now())
                .build();
        when(repository.findById("li-1")).thenReturn(Optional.of(report));
        when(repository.save(any(LostItemReport.class))).thenAnswer(inv -> inv.getArgument(0));

        var found = service.updateStatus("li-1", LostItemStatus.FOUND);
        assertEquals(LostItemStatus.FOUND, found.status());

        var returned = service.updateStatus("li-1", LostItemStatus.RETURNED);
        assertEquals(LostItemStatus.RETURNED, returned.status());
    }

    @Test
    void updateStatusRejectsInvalidTransition() {
        LostItemReport report = LostItemReport.builder()
                .id("li-1")
                .userId("u-cust-001")
                .itemDescription("Keys")
                .status(LostItemStatus.REPORTED)
                .createdAt(LocalDateTime.now())
                .build();
        when(repository.findById("li-1")).thenReturn(Optional.of(report));

        assertThrows(BadRequestException.class, () -> service.updateStatus("li-1", LostItemStatus.RETURNED));
        verify(repository, never()).save(any());
    }

    @Test
    void getByUserIdReturnsReports() {
        LostItemReport report = LostItemReport.builder()
                .id("li-1")
                .userId("u-cust-001")
                .itemDescription("Wallet")
                .status(LostItemStatus.REPORTED)
                .createdAt(LocalDateTime.now())
                .build();
        when(repository.findByUserIdOrderByCreatedAtDesc("u-cust-001")).thenReturn(List.of(report));

        var list = service.getByUserId("u-cust-001");
        assertEquals(1, list.size());
    }

    @Test
    void updateStatusThrowsWhenNotFound() {
        when(repository.findById("missing")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.updateStatus("missing", LostItemStatus.FOUND));
    }
}

