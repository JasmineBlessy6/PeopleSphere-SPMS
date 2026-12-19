package com.peoplesphere.spms.dto;

import com.peoplesphere.spms.entity.Attendance;
import com.peoplesphere.spms.enums.AttendanceStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalTime;

public class AttendanceCorrectionForm {
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime checkInTime;
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime checkOutTime;
    @NotNull(message = "Select a status")
    private AttendanceStatus status;
    @NotBlank(message = "A reason for the correction is required") @Size(max = 255)
    private String reason;

    public static AttendanceCorrectionForm from(Attendance a) {
        AttendanceCorrectionForm f = new AttendanceCorrectionForm();
        f.checkInTime = a.getCheckIn() == null ? null : a.getCheckIn().toLocalTime().withSecond(0).withNano(0);
        f.checkOutTime = a.getCheckOut() == null ? null : a.getCheckOut().toLocalTime().withSecond(0).withNano(0);
        f.status = a.getStatus();
        return f;
    }
    public LocalTime getCheckInTime() { return checkInTime; } public void setCheckInTime(LocalTime v) { this.checkInTime = v; }
    public LocalTime getCheckOutTime() { return checkOutTime; } public void setCheckOutTime(LocalTime v) { this.checkOutTime = v; }
    public AttendanceStatus getStatus() { return status; } public void setStatus(AttendanceStatus v) { this.status = v; }
    public String getReason() { return reason; } public void setReason(String v) { this.reason = v; }
}
