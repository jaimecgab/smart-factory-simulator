package com.smartfactory.simulator.dto;

import com.smartfactory.simulator.model.EventRecord;
import com.smartfactory.simulator.model.EventSeverity;
import java.time.Instant;

public record EventDto(
        Long id,
        Instant timestamp,
        EventSeverity severity,
        String station,
        String message
) {
    public static EventDto from(EventRecord event) {
        return new EventDto(event.getId(), event.getEventTime(), event.getSeverity(),
                event.getStation(), event.getMessage());
    }
}
