package com.dairyconnect.entity;

public enum ChargeType {
    DELIVERY_COMMISSION("Delivery commission"), PERFORMANCE_CHARGE("Performance charge");
    private final String label;
    ChargeType(String label) { this.label = label; }
    public String getLabel() { return label; }
}
