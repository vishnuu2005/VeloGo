package com.velogo.controller;

import com.velogo.domain.Ride;
import com.velogo.domain.enums.RideStatus;
import com.velogo.dto.CorporateInvoiceSummary;
import com.velogo.exception.BadRequestException;
import com.velogo.repository.RideRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

@RestController
@RequestMapping("/api/corporate")
@RequiredArgsConstructor
@Tag(name = "Corporate B2B Exports", description = "Downloadable monthly corporate invoice summaries")
public class CorporateInvoiceExportController {

    private final RideRepository rideRepository;

    @GetMapping("/{companyId}/invoices/export")
    @Operation(summary = "Export monthly corporate rides and spend as downloadable CSV")
    public ResponseEntity<byte[]> exportMonthlyCsv(
            @PathVariable String companyId,
            @RequestParam String month
    ) {
        YearMonth ym;
        try {
            ym = YearMonth.parse(month);
        } catch (DateTimeParseException ex) {
            throw new BadRequestException("Invalid month format. Expected YYYY-MM.");
        }

        LocalDateTime start = ym.atDay(1).atStartOfDay();
        LocalDateTime end = ym.atEndOfMonth().atTime(23, 59, 59);

        List<Ride> rides = rideRepository.findByCompanyIdAndStatusAndCompletedAtBetween(
                companyId, RideStatus.COMPLETED, start, end);

        BigDecimal totalSpend = rides.stream()
                .map(r -> r.getFinalFare() != null ? r.getFinalFare() : r.getEstimatedFare())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        CorporateInvoiceSummary summary = new CorporateInvoiceSummary(
                companyId, ym.toString(), rides.size(), totalSpend);

        StringBuilder csv = new StringBuilder();
        csv.append("CompanyId,Month,TotalRides,TotalSpend\n");
        csv.append(summary.companyId()).append(',')
                .append(summary.billingMonth()).append(',')
                .append(summary.totalRides()).append(',')
                .append(summary.totalSpend()).append('\n');
        csv.append("\nRideId,CompletedAt,Pickup,Dropoff,Fare\n");
        for (Ride r : rides) {
            BigDecimal fare = r.getFinalFare() != null ? r.getFinalFare() : r.getEstimatedFare();
            csv.append(r.getId()).append(',')
                    .append(r.getCompletedAt()).append(',')
                    .append('"').append(r.getPickupAddress().replace("\"", "\"\"")).append('"').append(',')
                    .append('"').append(r.getDestAddress().replace("\"", "\"\"")).append('"').append(',')
                    .append(fare).append('\n');
        }

        String filename = "invoices-" + companyId + "-" + ym + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}

