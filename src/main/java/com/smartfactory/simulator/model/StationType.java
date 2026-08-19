package com.smartfactory.simulator.model;

public enum StationType {
    RAW_MATERIAL("Raw Material Feeder", 2),
    CNC("CNC Machine", 4),
    ROBOT("Industrial Robot R-01", 2),
    INSPECTION("Vision Inspection", 2),
    PACKAGING("Packaging Cell", 2);

    private final String displayName;
    private final int cycleTicks;

    StationType(String displayName, int cycleTicks) {
        this.displayName = displayName;
        this.cycleTicks = cycleTicks;
    }

    public String displayName() {
        return displayName;
    }

    public int cycleTicks() {
        return cycleTicks;
    }
}
