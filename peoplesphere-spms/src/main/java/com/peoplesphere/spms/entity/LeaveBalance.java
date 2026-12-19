package com.peoplesphere.spms.entity;

import com.peoplesphere.spms.enums.LeaveType;
import jakarta.persistence.*;

@Entity
@Table(name = "leave_balances",
        uniqueConstraints = @UniqueConstraint(name = "uk_balance_emp_type_year", columnNames = {"employee_id", "leave_type", "balance_year"}))
public class LeaveBalance {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Enumerated(EnumType.STRING)
    @Column(name = "leave_type", nullable = false, length = 15)
    private LeaveType leaveType;

    @Column(name = "balance_year", nullable = false)
    private int balanceYear;

    @Column(name = "total_days", nullable = false)
    private int totalDays;

    /** Days consumed by APPROVED requests. */
    @Column(name = "used_days", nullable = false)
    private int usedDays;

    /** Days reserved by PENDING requests. */
    @Column(name = "pending_days", nullable = false)
    private int pendingDays;

    public LeaveBalance() {}
    public LeaveBalance(Employee employee, LeaveType type, int year, int total) {
        this.employee = employee; this.leaveType = type; this.balanceYear = year; this.totalDays = total;
    }

    public int getAvailableDays() { return totalDays - usedDays - pendingDays; }

    public Long getId() { return id; }
    public Employee getEmployee() { return employee; }
    public LeaveType getLeaveType() { return leaveType; }
    public int getBalanceYear() { return balanceYear; }
    public int getTotalDays() { return totalDays; } public void setTotalDays(int v) { this.totalDays = v; }
    public int getUsedDays() { return usedDays; } public void setUsedDays(int v) { this.usedDays = v; }
    public int getPendingDays() { return pendingDays; } public void setPendingDays(int v) { this.pendingDays = v; }
}
