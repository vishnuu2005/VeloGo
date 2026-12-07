package com.velogo;

import com.velogo.controller.CorporateInvoiceExportController;
import com.velogo.domain.Ride;
import com.velogo.domain.enums.RideStatus;
import com.velogo.exception.GlobalExceptionHandler;
import com.velogo.repository.RideRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class CorporateInvoiceExportControllerTest {

    @Mock
    private RideRepository rideRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CorporateInvoiceExportController(rideRepository))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void exportMonthlyCsvReturnsDownloadableCsv() throws Exception {
        Ride ride = Ride.builder()
                .id("r-corp-1")
                .pickupAddress("Indiranagar")
                .destAddress("Manyata Tech Park")
                .finalFare(new BigDecimal("320.00"))
                .completedAt(LocalDateTime.of(2026, 12, 5, 10, 0))
                .status(RideStatus.COMPLETED)
                .build();
        when(rideRepository.findByCompanyIdAndStatusAndCompletedAtBetween(
                eq("comp-1"), eq(RideStatus.COMPLETED), any(), any()))
                .thenReturn(List.of(ride));

        mockMvc.perform(get("/api/corporate/comp-1/invoices/export").param("month", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("invoices-comp-1-2026-12.csv")))
                .andExpect(content().contentType("text/csv"))
                .andExpect(content().string(containsString("r-corp-1")));
    }

    @Test
    void exportMonthlyCsvRejectsInvalidMonth() throws Exception {
        mockMvc.perform(get("/api/corporate/comp-1/invoices/export").param("month", "invalid"))
                .andExpect(status().isBadRequest());
    }
}

