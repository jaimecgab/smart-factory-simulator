package com.smartfactory.simulator.dto;

import com.smartfactory.simulator.model.FactoryState;
import java.time.Instant;

public record FactoryStatusDto(
        FactoryState state,
        boolean running,
        Instant startedAt,
        long operatingTimeSeconds,
        int activeParts
) {
}
