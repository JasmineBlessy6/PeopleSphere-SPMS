package com.peoplesphere.spms.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class PayrollGenerateForm {
    @NotBlank(message = "Select a pay period") @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "Pay period must be in yyyy-MM format")
    private String period;

    /** Empty means "all active employees". */
    private Long employeeId;

    @NotNull @DecimalMin(value = "0.00", message = "Cannot be negative") @Digits(integer = 10, fraction = 2)
    private BigDecimal allowances = BigDecimal.ZERO;
    @NotNull @DecimalMin(value = "0.00", message = "Cannot be negative") @Digits(integer = 10, fraction = 2)
    private BigDecimal bonuses = BigDecimal.ZERO;
    @NotNull @DecimalMin(value = "0.00", message = "Cannot be negative") @Digits(integer = 10, fraction = 2)
    private BigDecimal deductions = BigDecimal.ZERO;
    @NotNull @DecimalMin(value = "0.00", message = "Cannot be negative") @DecimalMax(value = "100.00", message = "Cannot exceed 100")
    @Digits(integer = 3, fraction = 2)
    private BigDecimal taxPercent = BigDecimal.ZERO;

    public String getPeriod() { return period; } public void setPeriod(String v) { this.period = v; }
    public Long getEmployeeId() { return employeeId; } public void setEmployeeId(Long v) { this.employeeId = v; }
    public BigDecimal getAllowances() { return allowances; } public void setAllowances(BigDecimal v) { this.allowances = v; }
    public BigDecimal getBonuses() { return bonuses; } public void setBonuses(BigDecimal v) { this.bonuses = v; }
    public BigDecimal getDeductions() { return deductions; } public void setDeductions(BigDecimal v) { this.deductions = v; }
    public BigDecimal getTaxPercent() { return taxPercent; } public void setTaxPercent(BigDecimal v) { this.taxPercent = v; }
}
