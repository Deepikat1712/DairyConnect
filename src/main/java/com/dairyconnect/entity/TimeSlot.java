package com.dairyconnect.entity;

public enum TimeSlot {
    MORNING("Morning"), EVENING("Evening");
    private final String label;
    TimeSlot(String label) { this.label = label; }
    public String getLabel() { return label; }
}
