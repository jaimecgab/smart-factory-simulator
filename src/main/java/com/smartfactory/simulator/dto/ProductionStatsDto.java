package com.smartfactory.simulator.dto;

public record ProductionStatsDto(
        long totalParts,
        long goodParts,
        long rejectedParts,
        double productionPerMinute,
        long operatingTimeSeconds,
        long failureCount,
        double oeePercent,
        double qualityPercent
) {
}
