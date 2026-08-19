package com.smartfactory.simulator.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "production_snapshots")
public class ProductionSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Instant capturedAt;
    private long totalParts;
    private long goodParts;
    private long rejectedParts;
    private long failureCount;
    private long operatingTimeMillis;

    protected ProductionSnapshot() {
    }

    public ProductionSnapshot(Instant capturedAt, long totalParts, long goodParts, long rejectedParts,
                              long failureCount, long operatingTimeMillis) {
        this.capturedAt = capturedAt;
        this.totalParts = totalParts;
        this.goodParts = goodParts;
        this.rejectedParts = rejectedParts;
        this.failureCount = failureCount;
        this.operatingTimeMillis = operatingTimeMillis;
    }

    public Long getId() {
        return id;
    }

    public Instant getCapturedAt() {
        return capturedAt;
    }

    public long getTotalParts() {
        return totalParts;
    }

    public long getGoodParts() {
        return goodParts;
    }

    public long getRejectedParts() {
        return rejectedParts;
    }

    public long getFailureCount() {
        return failureCount;
    }

    public long getOperatingTimeMillis() {
        return operatingTimeMillis;
    }
}
