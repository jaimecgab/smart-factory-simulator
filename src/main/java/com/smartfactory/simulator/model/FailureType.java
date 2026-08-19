package com.smartfactory.simulator.model;

public enum FailureType {
    BLOCKED_SENSOR("Blocked sensor"),
    OVERTEMPERATURE("Temperature above threshold"),
    ROBOT_STOPPED("Robot emergency stop"),
    MATERIAL_STARVATION("Waiting for raw material"),
    MAINTENANCE_REQUIRED("Preventive maintenance required");

    private final String description;

    FailureType(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }
}
