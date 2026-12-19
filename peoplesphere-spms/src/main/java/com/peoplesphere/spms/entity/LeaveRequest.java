package com.peoplesphere.spms.entity;

import com.peoplesphere.spms.enums.LeaveStatus;
import com.peoplesphere.spms.enums.LeaveType;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "leave_requests", indexes = {
        @Index(name = "idx_leave_emp", columnList = "employee_id"),
        @Index(name = "idx_leave_status", columnList = "status"),
        @Index(name = "idx_leave_dates", columnList = "start_date,end_date")})
public class LeaveRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Enumerated(EnumType.STRING)
    @Column(name = "leave_type", nullable = false, length = 15)
    private LeaveType leaveType;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    /** Working days (Mon-Fri) covered by the request. */
    @Column(nullable = false)
    private int days;

    @Column(nullable = false, length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private LeaveStatus status = LeaveStatus.PENDING;

    @Column(name = "applied_at", nullable = false)
    private LocalDateTime appliedAt;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "reviewed_by")
    private Employee reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "review_comment", length = 500)
    private String reviewComment;

    public LeaveRequest() {}

    public Long getId() { return id; }
    public Employee getEmployee() { return employee; } public void setEmployee(Employee v) { this.employee = v; }
    public LeaveType getLeaveType() { return leaveType; } public void setLeaveType(LeaveType v) { this.leaveType = v; }
    public LocalDate getStartDate() { return startDate; } public void setStartDate(LocalDate v) { this.startDate = v; }
    public LocalDate getEndDate() { return endDate; } public void setEndDate(LocalDate v) { this.endDate = v; }
    public int getDays() { return days; } public void setDays(int v) { this.days = v; }
    public String getReason() { return reason; } public void setReason(String v) { this.reason = v; }
    public LeaveStatus getStatus() { return status; } public void setStatus(LeaveStatus v) { this.status = v; }
    public LocalDateTime getAppliedAt() { return appliedAt; } public void setAppliedAt(LocalDateTime v) { this.appliedAt = v; }
    public Employee getReviewedBy() { return reviewedBy; } public void setReviewedBy(Employee v) { this.reviewedBy = v; }
    public LocalDateTime getReviewedAt() { return reviewedAt; } public void setReviewedAt(LocalDateTime v) { this.reviewedAt = v; }
    public String getReviewComment() { return reviewComment; } public void setReviewComment(String v) { this.reviewComment = v; }
}
