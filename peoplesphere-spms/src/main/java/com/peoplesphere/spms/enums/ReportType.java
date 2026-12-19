package com.peoplesphere.spms.enums;

public enum ReportType {
    EMPLOYEES("employees", "Employee Report", "bi-people"),
    DEPARTMENTS("departments", "Department Report", "bi-diagram-3"),
    ATTENDANCE_DAILY("attendance-daily", "Daily Attendance Report", "bi-calendar-day"),
    ATTENDANCE_MONTHLY("attendance-monthly", "Monthly Attendance Report", "bi-calendar-month"),
    LEAVE_SUMMARY("leave-summary", "Leave Summary", "bi-calendar2-range"),
    LEAVE_PENDING("leave-pending", "Pending Leave Report", "bi-hourglass-split"),
    PAYROLL("payroll", "Monthly Payroll Report", "bi-cash-stack");

    private final String slug;
    private final String title;
    private final String icon;

    ReportType(String slug, String title, String icon) { this.slug = slug; this.title = title; this.icon = icon; }
    public String getSlug() { return slug; }
    public String getTitle() { return title; }
    public String getIcon() { return icon; }

    public static ReportType fromSlug(String slug) {
        for (ReportType t : values()) if (t.slug.equals(slug)) return t;
        return null;
    }
}
