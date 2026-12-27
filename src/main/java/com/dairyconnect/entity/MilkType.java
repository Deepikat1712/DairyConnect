package com.dairyconnect.entity;

public enum MilkType {
    COW("Cow milk"), BUFFALO("Buffalo milk");
    private final String label;
    MilkType(String label) { this.label = label; }
    public String getLabel() { return label; }
}
