package com.peoplesphere.spms.dto;

import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.enums.EmploymentStatus;
import com.peoplesphere.spms.enums.Role;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

public class EmployeeForm {
    private String employeeCode;

    @NotBlank(message = "Full name is required") @Size(max = 120)
    private String fullName;

    @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") @Size(max = 150)
    private String email;

    @Pattern(regexp = "^[0-9+\\-() ]{7,20}$", message = "Enter a valid phone number (7-20 digits, + - ( ) allowed)")
    private String phone;

    @Size(max = 255)
    private String address;

    @NotNull(message = "Date of birth is required") @Past(message = "Date of birth must be in the past")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateOfBirth;

    @NotNull(message = "Select a department")
    private Long departmentId;

    @NotBlank(message = "Designation is required") @Size(max = 100)
    private String designation;

    @NotNull(message = "Date of joining is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateOfJoining;

    @NotNull(message = "Select employment status")
    private EmploymentStatus status = EmploymentStatus.ACTIVE;

    @NotNull(message = "Basic salary is required") @DecimalMin(value = "0.01", message = "Basic salary must be greater than zero")
    @Digits(integer = 10, fraction = 2, message = "Up to 10 digits and 2 decimals")
    private BigDecimal basicSalary;

    @NotNull(message = "Select a system role")
    private Role role = Role.EMPLOYEE;

    /** Only used when creating an employee. */
    private String initialPassword;

    public static EmployeeForm from(Employee e) {
        EmployeeForm f = new EmployeeForm();
        f.employeeCode = e.getEmployeeCode(); f.fullName = e.getFullName(); f.email = e.getEmail(); f.phone = e.getPhone();
        f.address = e.getAddress(); f.dateOfBirth = e.getDateOfBirth();
        f.departmentId = e.getDepartment() == null ? null : e.getDepartment().getId();
        f.designation = e.getDesignation(); f.dateOfJoining = e.getDateOfJoining(); f.status = e.getStatus();
        f.basicSalary = e.getBasicSalary(); f.role = e.getUser() == null ? Role.EMPLOYEE : e.getUser().getRole();
        return f;
    }

    public String getEmployeeCode() { return employeeCode; } public void setEmployeeCode(String v) { this.employeeCode = v; }
    public String getFullName() { return fullName; } public void setFullName(String v) { this.fullName = v; }
    public String getEmail() { return email; } public void setEmail(String v) { this.email = v; }
    public String getPhone() { return phone; } public void setPhone(String v) { this.phone = v; }
    public String getAddress() { return address; } public void setAddress(String v) { this.address = v; }
    public LocalDate getDateOfBirth() { return dateOfBirth; } public void setDateOfBirth(LocalDate v) { this.dateOfBirth = v; }
    public Long getDepartmentId() { return departmentId; } public void setDepartmentId(Long v) { this.departmentId = v; }
    public String getDesignation() { return designation; } public void setDesignation(String v) { this.designation = v; }
    public LocalDate getDateOfJoining() { return dateOfJoining; } public void setDateOfJoining(LocalDate v) { this.dateOfJoining = v; }
    public EmploymentStatus getStatus() { return status; } public void setStatus(EmploymentStatus v) { this.status = v; }
    public BigDecimal getBasicSalary() { return basicSalary; } public void setBasicSalary(BigDecimal v) { this.basicSalary = v; }
    public Role getRole() { return role; } public void setRole(Role v) { this.role = v; }
    public String getInitialPassword() { return initialPassword; } public void setInitialPassword(String v) { this.initialPassword = v; }
}
