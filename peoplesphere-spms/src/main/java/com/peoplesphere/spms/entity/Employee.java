package com.peoplesphere.spms.entity;

import com.peoplesphere.spms.enums.EmploymentStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "employees", indexes = {
        @Index(name = "idx_emp_department", columnList = "department_id"),
        @Index(name = "idx_emp_status", columnList = "status"),
        @Index(name = "idx_emp_name", columnList = "full_name")
})
public class Employee {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_code", nullable = false, unique = true, length = 20)
    private String employeeCode;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(length = 25)
    private String phone;

    @Column(length = 255)
    private String address;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "department_id")
    private Department department;

    @Column(length = 100)
    private String designation;

    @Column(name = "date_of_joining", nullable = false)
    private LocalDate dateOfJoining;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EmploymentStatus status = EmploymentStatus.ACTIVE;

    @Column(name = "basic_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal basicSalary = BigDecimal.ZERO;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /** Inverse side of the login account (one account per employee profile). */
    @OneToOne(mappedBy = "employee", fetch = FetchType.EAGER)
    private User user;

    public Employee() {}

    public String getInitials() {
        if (fullName == null || fullName.isBlank()) return "?";
        String[] parts = fullName.trim().split("\\s+");
        String s = parts[0].substring(0, 1);
        if (parts.length > 1) s += parts[parts.length - 1].substring(0, 1);
        return s.toUpperCase();
    }
    public boolean isActive() { return status == EmploymentStatus.ACTIVE; }

    public Long getId() { return id; }
    public String getEmployeeCode() { return employeeCode; } public void setEmployeeCode(String v) { this.employeeCode = v; }
    public String getFullName() { return fullName; } public void setFullName(String v) { this.fullName = v; }
    public String getEmail() { return email; } public void setEmail(String v) { this.email = v; }
    public String getPhone() { return phone; } public void setPhone(String v) { this.phone = v; }
    public String getAddress() { return address; } public void setAddress(String v) { this.address = v; }
    public LocalDate getDateOfBirth() { return dateOfBirth; } public void setDateOfBirth(LocalDate v) { this.dateOfBirth = v; }
    public Department getDepartment() { return department; } public void setDepartment(Department v) { this.department = v; }
    public String getDesignation() { return designation; } public void setDesignation(String v) { this.designation = v; }
    public LocalDate getDateOfJoining() { return dateOfJoining; } public void setDateOfJoining(LocalDate v) { this.dateOfJoining = v; }
    public EmploymentStatus getStatus() { return status; } public void setStatus(EmploymentStatus v) { this.status = v; }
    public BigDecimal getBasicSalary() { return basicSalary; } public void setBasicSalary(BigDecimal v) { this.basicSalary = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public User getUser() { return user; } public void setUser(User user) { this.user = user; }
}
