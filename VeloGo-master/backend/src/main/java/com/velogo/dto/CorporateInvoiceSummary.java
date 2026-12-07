package com.velogo.dto;

import java.math.BigDecimal;

public record CorporateInvoiceSummary(
        String companyId,
        String billingMonth,
        long totalRides,
        BigDecimal totalSpend
) {
}

