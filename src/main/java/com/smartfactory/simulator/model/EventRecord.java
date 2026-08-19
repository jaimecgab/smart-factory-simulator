package com.smartfactory.simulator.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "factory_events", indexes = @Index(name = "idx_event_timestamp", columnList = "eventTime"))
public class EventRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Instant eventTime;
    @Enumerated(EnumType.STRING)
    private EventSeverity severity;
    private String station;
    private String message;

    protected EventRecord() {
    }

    public EventRecord(Instant eventTime, EventSeverity severity, String station, String message) {
        this.eventTime = eventTime;
        this.severity = severity;
        this.station = station;
        this.message = message;
    }

    public Long getId() {
        return id;
    }

    public Instant getEventTime() {
        return eventTime;
    }

    public EventSeverity getSeverity() {
        return severity;
    }

    public String getStation() {
        return station;
    }

    public String getMessage() {
        return message;
    }
}
