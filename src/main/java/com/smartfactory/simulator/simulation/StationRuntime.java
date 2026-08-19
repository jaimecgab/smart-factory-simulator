package com.smartfactory.simulator.simulation;

import com.smartfactory.simulator.dto.MachineDto;
import com.smartfactory.simulator.model.EquipmentState;
import com.smartfactory.simulator.model.PartWorkItem;
import com.smartfactory.simulator.model.StationType;

public final class StationRuntime {

    private final StationType type;
    private EquipmentState state = EquipmentState.STOPPED;
    private long cyclesCompleted;
    private long activeTimeMillis;
    private long failureCount;
    private PartWorkItem currentPart;
    private int remainingTicks;
    private int recoveryTicks;

    public StationRuntime(StationType type) {
        this.type = type;
    }

    public StationType type() {
        return type;
    }

    public EquipmentState state() {
        return state;
    }

    public void state(EquipmentState state) {
        this.state = state;
    }

    public PartWorkItem currentPart() {
        return currentPart;
    }

    public void assign(PartWorkItem part) {
        currentPart = part;
        remainingTicks = type.cycleTicks();
    }

    public boolean advanceCycle() {
        remainingTicks--;
        return remainingTicks <= 0;
    }

    public PartWorkItem completeCycle() {
        PartWorkItem completed = currentPart;
        currentPart = null;
        cyclesCompleted++;
        return completed;
    }

    public void addActiveTime(long millis) {
        activeTimeMillis += millis;
    }

    public void fail(int recoveryTicks) {
        state = EquipmentState.ERROR;
        failureCount++;
        this.recoveryTicks = recoveryTicks;
    }

    public int decrementRecovery() {
        return --recoveryTicks;
    }

    public int recoveryTicks() {
        return recoveryTicks;
    }

    public void reset() {
        state = EquipmentState.STOPPED;
        cyclesCompleted = 0;
        activeTimeMillis = 0;
        failureCount = 0;
        currentPart = null;
        remainingTicks = 0;
        recoveryTicks = 0;
    }

    public MachineDto toDto() {
        return new MachineDto(type, type.displayName(), state, cyclesCompleted,
                activeTimeMillis / 1000, failureCount,
                currentPart == null ? null : currentPart.label());
    }
}
