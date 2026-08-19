package com.smartfactory.simulator.model;

import java.time.Instant;

public record PartWorkItem(long sequence, Instant createdAt) {

    public String label() {
        return "Part #%03d".formatted(sequence);
    }
}
