package com.smartfactory.simulator.dto;

import com.smartfactory.simulator.model.EquipmentState;

public record RobotDto(
        String name,
        EquipmentState state,
        long cyclesCompleted,
        String currentPart,
        long operatingTimeSeconds,
        long failureCount
) {
}
