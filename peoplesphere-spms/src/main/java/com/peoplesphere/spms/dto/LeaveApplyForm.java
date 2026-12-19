package com.peoplesphere.spms.dto;

import com.peoplesphere.spms.enums.LeaveType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class LeaveApplyForm {
    @NotNull(message = "Select a leave type")
    private LeaveType leaveType;

    @NotNull(message = "Start date is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @NotNull(message = "End date is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    @NotBlank(message = "Please give a reason") @Size(min = 5, max = 500, message = "Reason must be 5-500 characters")
    private String reason;

    public LeaveType getLeaveType() { return leaveType; } public void setLeaveType(LeaveType v) { this.leaveType = v; }
    public LocalDate getStartDate() { return startDate; } public void setStartDate(LocalDate v) { this.startDate = v; }
    public LocalDate getEndDate() { return endDate; } public void setEndDate(LocalDate v) { this.endDate = v; }
    public String getReason() { return reason; } public void setReason(String v) { this.reason = v; }
}
