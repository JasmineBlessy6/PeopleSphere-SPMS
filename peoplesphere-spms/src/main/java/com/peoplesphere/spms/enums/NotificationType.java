package com.peoplesphere.spms.enums;

public enum NotificationType {
    LEAVE("bi-calendar2-check"), PAYROLL("bi-wallet2"), ATTENDANCE("bi-clock-history"), SYSTEM("bi-info-circle");
    private final String icon;
    NotificationType(String icon) { this.icon = icon; }
    public String getIcon() { return icon; }
}
