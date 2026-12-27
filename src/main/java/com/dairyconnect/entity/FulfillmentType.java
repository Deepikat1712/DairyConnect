package com.dairyconnect.entity;

public enum FulfillmentType {
    PICKUP("Direct farm pickup"), DELIVERY("Home delivery");
    private final String label;
    FulfillmentType(String label) { this.label = label; }
    public String getLabel() { return label; }
}
