package com.smartfactory.simulator.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "factory_failures")
public class FailureRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Instant occurredAt;
    @Enumerated(EnumType.STRING)
    private FailureType type;
    @Enumerated(EnumType.STRING)
    private StationType station;
    private boolean manuallyInjected;

    protected FailureRecord() {
    }

    public FailureRecord(Instant occurredAt, FailureType type, StationType station, boolean manuallyInjected) {
        this.occurredAt = occurredAt;
        this.type = type;
        this.station = station;
        this.manuallyInjected = manuallyInjected;
    }

    public Long getId() {
        return id;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public FailureType getType() {
        return type;
    }

    public StationType getStation() {
        return station;
    }

    public boolean isManuallyInjected() {
        return manuallyInjected;
    }
}
