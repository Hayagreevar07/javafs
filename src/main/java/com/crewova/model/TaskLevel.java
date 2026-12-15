package com.crewova.model;

public enum TaskLevel {
    LOW(1.0),
    MEDIUM(1.35),
    HIGH(1.75),
    CRITICAL(2.15);

    private final double multiplier;

    TaskLevel(double multiplier) {
        this.multiplier = multiplier;
    }

    public double getMultiplier() {
        return multiplier;
    }
}
