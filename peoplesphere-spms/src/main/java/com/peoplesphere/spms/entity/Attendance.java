package com.peoplesphere.spms.entity;

import com.peoplesphere.spms.enums.AttendanceStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "attendance",
        uniqueConstraints = @UniqueConstraint(name = "uk_attendance_emp_date", columnNames = {"employee_id", "attendance_date"}),
        indexes = {@Index(name = "idx_att_date", columnList = "attendance_date"), @Index(name = "idx_att_status", columnList = "status")})
public class Attendance {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    @Column(name = "check_in")
    private LocalDateTime checkIn;

    @Column(name = "check_out")
    private LocalDateTime checkOut;

    @Column(name = "work_hours", precision = 5, scale = 2)
    private BigDecimal workHours;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private AttendanceStatus status;

    @Column(length = 255)
    private String remarks;

    @Column(nullable = false)
    private boolean corrected = false;

    public Attendance() {}
    public Attendance(Employee employee, LocalDate date, AttendanceStatus status) {
        this.employee = employee; this.attendanceDate = date; this.status = status;
    }

    public Long getId() { return id; }
    public Employee getEmployee() { return employee; } public void setEmployee(Employee v) { this.employee = v; }
    public LocalDate getAttendanceDate() { return attendanceDate; } public void setAttendanceDate(LocalDate v) { this.attendanceDate = v; }
    public LocalDateTime getCheckIn() { return checkIn; } public void setCheckIn(LocalDateTime v) { this.checkIn = v; }
    public LocalDateTime getCheckOut() { return checkOut; } public void setCheckOut(LocalDateTime v) { this.checkOut = v; }
    public BigDecimal getWorkHours() { return workHours; } public void setWorkHours(BigDecimal v) { this.workHours = v; }
    public AttendanceStatus getStatus() { return status; } public void setStatus(AttendanceStatus v) { this.status = v; }
    public String getRemarks() { return remarks; } public void setRemarks(String v) { this.remarks = v; }
    public boolean isCorrected() { return corrected; } public void setCorrected(boolean v) { this.corrected = v; }
}
