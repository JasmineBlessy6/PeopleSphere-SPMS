package com.peoplesphere.spms.enums;

public enum LeaveType {
    CASUAL("Casual Leave", true), SICK("Sick Leave", true), EARNED("Earned Leave", true), UNPAID("Unpaid Leave", false);
    private final String label;
    private final boolean tracked;
    LeaveType(String label, boolean tracked) { this.label = label; this.tracked = tracked; }
    public String getLabel() { return label; }
    /** Tracked types have a yearly balance. Unpaid leave has no balance limit. */
    public boolean isTracked() { return tracked; }
}
