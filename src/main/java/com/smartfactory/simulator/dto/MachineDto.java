package com.smartfactory.simulator.dto;

import com.smartfactory.simulator.model.EquipmentState;
import com.smartfactory.simulator.model.StationType;

public record MachineDto(
        StationType station,
        String name,
        EquipmentState state,
        long cyclesCompleted,
        long activeTimeSeconds,
        long failureCount,
        String currentPart
) {
}
