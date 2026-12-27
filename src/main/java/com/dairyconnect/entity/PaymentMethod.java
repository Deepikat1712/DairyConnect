package com.dairyconnect.entity;

public enum PaymentMethod {
    CASH_ON_PICKUP("Cash on pickup"), CASH_ON_DELIVERY("Cash on delivery"), SIMULATED("Simulated online payment");
    private final String label;
    PaymentMethod(String label) { this.label = label; }
    public String getLabel() { return label; }
}
