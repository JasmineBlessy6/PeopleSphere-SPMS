package com.peoplesphere.spms.enums;

public enum AttendanceStatus {
    PRESENT("Present"), ABSENT("Absent"), LATE("Late"), HALF_DAY("Half Day");
    private final String label;
    AttendanceStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
