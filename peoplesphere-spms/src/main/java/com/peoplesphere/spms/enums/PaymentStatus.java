package com.peoplesphere.spms.enums;

public enum PaymentStatus {
    PENDING("Pending"), PAID("Paid");
    private final String label;
    PaymentStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
