package com.loadloop.dto;

import java.math.BigDecimal;

/**
 * Live platform-wide metrics displayed on the landing page.
 */
public record PlatformStatsDto(
        long availableTrucks,
        long activeLoads,
        long successfulMatches,
        BigDecimal fuelSavedLiters,
        BigDecimal co2SavedKg
) {
}
