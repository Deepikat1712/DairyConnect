package com.dairyconnect.entity;

public enum Role {
    FARMER("Farmer"), CONSUMER("Consumer"), DELIVERY_PARTNER("Delivery partner"), ADMIN("Admin");
    private final String label;
    Role(String label) { this.label = label; }
    public String getLabel() { return label; }
}
