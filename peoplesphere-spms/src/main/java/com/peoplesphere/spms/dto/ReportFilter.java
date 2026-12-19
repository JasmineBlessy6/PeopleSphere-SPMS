package com.peoplesphere.spms.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class ReportFilter {
    private String q = "";
    private Long departmentId;
    private String status;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;
    private String month;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate to;

    public String getQ() { return q == null ? "" : q.trim(); } public void setQ(String v) { this.q = v; }
    public Long getDepartmentId() { return departmentId; } public void setDepartmentId(Long v) { this.departmentId = v; }
    public String getStatus() { return status; } public void setStatus(String v) { this.status = v; }
    public LocalDate getDate() { return date; } public void setDate(LocalDate v) { this.date = v; }
    public String getMonth() { return month; } public void setMonth(String v) { this.month = v; }
    public LocalDate getFrom() { return from; } public void setFrom(LocalDate v) { this.from = v; }
    public LocalDate getTo() { return to; } public void setTo(LocalDate v) { this.to = v; }
}
