package com.crewova.model;

public enum TaskCapacitySize {
    SMALL(1.0),
    MEDIUM(1.6),
    LARGE(2.4);

    private final double weight;

    TaskCapacitySize(double weight) {
        this.weight = weight;
    }

    public double getWeight() {
        return weight;
    }
}
