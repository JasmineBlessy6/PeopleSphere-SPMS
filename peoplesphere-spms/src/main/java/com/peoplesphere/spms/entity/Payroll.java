package com.peoplesphere.spms.entity;

import com.peoplesphere.spms.enums.PaymentStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.Locale;

@Entity
@Table(name = "payroll",
        uniqueConstraints = @UniqueConstraint(name = "uk_payroll_emp_period", columnNames = {"employee_id", "pay_year", "pay_month"}),
        indexes = @Index(name = "idx_payroll_period", columnList = "pay_year,pay_month"))
public class Payroll {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "pay_year", nullable = false)
    private int payYear;

    @Column(name = "pay_month", nullable = false)
    private int payMonth;

    @Column(name = "basic_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal basicSalary;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal allowances = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal bonuses = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal deductions = BigDecimal.ZERO;

    @Column(name = "tax_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal taxPercent = BigDecimal.ZERO;

    @Column(name = "tax_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "net_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal netSalary;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 15)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Column(name = "payment_date")
    private LocalDate paymentDate;

    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "generated_by")
    private Employee generatedBy;

    public Payroll() {}

    public String getPeriodLabel() { return Month.of(payMonth).getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + payYear; }
    public String getPayPeriod() { return String.format("%04d-%02d", payYear, payMonth); }
    public BigDecimal getGrossSalary() { return basicSalary.add(allowances).add(bonuses); }

    public Long getId() { return id; }
    public Employee getEmployee() { return employee; } public void setEmployee(Employee v) { this.employee = v; }
    public int getPayYear() { return payYear; } public void setPayYear(int v) { this.payYear = v; }
    public int getPayMonth() { return payMonth; } public void setPayMonth(int v) { this.payMonth = v; }
    public BigDecimal getBasicSalary() { return basicSalary; } public void setBasicSalary(BigDecimal v) { this.basicSalary = v; }
    public BigDecimal getAllowances() { return allowances; } public void setAllowances(BigDecimal v) { this.allowances = v; }
    public BigDecimal getBonuses() { return bonuses; } public void setBonuses(BigDecimal v) { this.bonuses = v; }
    public BigDecimal getDeductions() { return deductions; } public void setDeductions(BigDecimal v) { this.deductions = v; }
    public BigDecimal getTaxPercent() { return taxPercent; } public void setTaxPercent(BigDecimal v) { this.taxPercent = v; }
    public BigDecimal getTaxAmount() { return taxAmount; } public void setTaxAmount(BigDecimal v) { this.taxAmount = v; }
    public BigDecimal getNetSalary() { return netSalary; } public void setNetSalary(BigDecimal v) { this.netSalary = v; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; } public void setPaymentStatus(PaymentStatus v) { this.paymentStatus = v; }
    public LocalDate getPaymentDate() { return paymentDate; } public void setPaymentDate(LocalDate v) { this.paymentDate = v; }
    public LocalDateTime getGeneratedAt() { return generatedAt; } public void setGeneratedAt(LocalDateTime v) { this.generatedAt = v; }
    public Employee getGeneratedBy() { return generatedBy; } public void setGeneratedBy(Employee v) { this.generatedBy = v; }
}
