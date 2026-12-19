package com.peoplesphere.spms.enums;

public enum EmploymentStatus {
    ACTIVE("Active"), INACTIVE("Inactive");
    private final String label;
    EmploymentStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
