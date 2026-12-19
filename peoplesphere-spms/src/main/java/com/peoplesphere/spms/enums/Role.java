package com.peoplesphere.spms.enums;

public enum Role {
    HR("HR Administrator"), EMPLOYEE("Employee");
    private final String label;
    Role(String label) { this.label = label; }
    public String getLabel() { return label; }
}
