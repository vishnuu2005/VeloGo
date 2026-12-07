package com.velogo.config;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Component
public class SurgePricingConfig {

    public record SurgeWindow(BigDecimal multiplier, String label) {
    }

    private static final LocalTime MORNING_START = LocalTime.of(8, 0);
    private static final LocalTime MORNING_END = LocalTime.of(10, 30);
    private static final LocalTime EVENING_START = LocalTime.of(17, 30);
    private static final LocalTime EVENING_END = LocalTime.of(21, 0);
    private static final LocalTime NIGHT_START = LocalTime.of(23, 0);
    private static final LocalTime NIGHT_END = LocalTime.of(5, 0);

    public SurgeWindow resolveSurge(LocalDateTime timestamp) {
        LocalTime time = (timestamp != null ? timestamp : LocalDateTime.now()).toLocalTime();

        if (!time.isBefore(MORNING_START) && !time.isAfter(MORNING_END)) {
            return new SurgeWindow(new BigDecimal("1.40"), "Morning Peak (1.4x)");
        }
        if (!time.isBefore(EVENING_START) && !time.isAfter(EVENING_END)) {
            return new SurgeWindow(new BigDecimal("1.50"), "Evening Peak (1.5x)");
        }
        if (!time.isBefore(NIGHT_START) || !time.isAfter(NIGHT_END)) {
            return new SurgeWindow(new BigDecimal("1.25"), "Late Night (1.25x)");
        }
        return new SurgeWindow(BigDecimal.ONE.setScale(2), "Standard");
    }
}

