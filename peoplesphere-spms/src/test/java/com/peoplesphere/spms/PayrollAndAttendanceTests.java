package com.peoplesphere.spms;

import com.peoplesphere.spms.entity.Attendance;
import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.entity.Payroll;
import com.peoplesphere.spms.enums.AttendanceStatus;
import com.peoplesphere.spms.repository.AttendanceRepository;
import com.peoplesphere.spms.repository.EmployeeRepository;
import com.peoplesphere.spms.repository.PayrollRepository;
import com.peoplesphere.spms.service.PayrollService;
import com.peoplesphere.spms.util.PasswordPolicy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PayrollAndAttendanceTests extends AbstractIntegrationTest {

    @Autowired EmployeeRepository employees;
    @Autowired PayrollRepository payrolls;
    @Autowired AttendanceRepository attendance;
    @Autowired PayrollService payrollService;

    // 10. Prevention of duplicate payroll
    @Test
    void duplicatePayrollForSameEmployeeAndPeriodIsPrevented() throws Exception {
        Employee emp3 = employees.findByEmployeeCode("EMP003").orElseThrow();
        String period = YearMonth.now().toString();
        MockHttpSession hr = loginHr("HR001");

        mvc.perform(post("/hr/payroll/generate").session(hr).with(csrf()).param("period", period).param("employeeId", emp3.getId().toString())
                        .param("allowances", "1000").param("bonuses", "0").param("deductions", "0").param("taxPercent", "5"))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("success"));
        assertThat(payrolls.countByEmployeeIdAndPayYearAndPayMonth(emp3.getId(), YearMonth.now().getYear(), YearMonth.now().getMonthValue())).isEqualTo(1);

        mvc.perform(post("/hr/payroll/generate").session(hr).with(csrf()).param("period", period).param("employeeId", emp3.getId().toString())
                        .param("allowances", "1000").param("bonuses", "0").param("deductions", "0").param("taxPercent", "5"))
                .andExpect(status().isOk()).andExpect(view().name("hr/payroll-generate")).andExpect(model().attributeExists("error"));
        assertThat(payrolls.countByEmployeeIdAndPayYearAndPayMonth(emp3.getId(), YearMonth.now().getYear(), YearMonth.now().getMonthValue())).isEqualTo(1);
    }

    @Test
    void bulkGenerationSkipsExistingAndCreatesOnePerEmployee() throws Exception {
        MockHttpSession hr = loginHr("HR001");
        String period = YearMonth.now().toString();
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/hr/payroll/generate").session(hr).with(csrf()).param("period", period)
                    .param("allowances", "0").param("bonuses", "0").param("deductions", "0").param("taxPercent", "0"));
        }
        for (Employee e : employees.findAll()) {
            assertThat(payrolls.countByEmployeeIdAndPayYearAndPayMonth(e.getId(), YearMonth.now().getYear(), YearMonth.now().getMonthValue())).isEqualTo(1);
        }
    }

    @Test
    void netSalaryFormulaUsesBigDecimal() {
        Employee e = employees.findByEmployeeCode("EMP001").orElseThrow();   // basic 70000.00
        Payroll p = payrollService.buildPayroll(e, YearMonth.of(2026, 1), new BigDecimal("5000"), new BigDecimal("2000"),
                new BigDecimal("1000"), new BigDecimal("10"), e);
        assertThat(p.getTaxAmount()).isEqualByComparingTo("7700.00");            // 10% of (70000+5000+2000)
        assertThat(p.getNetSalary()).isEqualByComparingTo("68300.00");           // 77000 - 1000 - 7700
    }

    @Test
    void employeeCannotGeneratePayrollAndFutureMonthsAreRejected() throws Exception {
        MockHttpSession emp = loginEmployee("EMP001");
        mvc.perform(post("/hr/payroll/generate").session(emp).with(csrf()).param("period", YearMonth.now().toString())).andExpect(status().isForbidden());
        MockHttpSession hr = loginHr("HR001");
        mvc.perform(post("/hr/payroll/generate").session(hr).with(csrf()).param("period", YearMonth.now().plusMonths(2).toString())
                        .param("allowances", "0").param("bonuses", "0").param("deductions", "0").param("taxPercent", "0"))
                .andExpect(status().isOk()).andExpect(model().attributeExists("error"));
    }

    @Test
    void checkInTwiceAndCheckOutWithoutCheckInAreRejected() throws Exception {
        MockHttpSession emp = loginEmployee("EMP003");
        mvc.perform(post("/my/attendance/check-out").session(emp).with(csrf()).header("Referer", "http://localhost/my/attendance"))
                .andExpect(flash().attributeExists("error"));
        mvc.perform(post("/my/attendance/check-in").session(emp).with(csrf())).andExpect(flash().attributeExists("success"));
        mvc.perform(post("/my/attendance/check-in").session(emp).with(csrf()).header("Referer", "http://localhost/my/attendance"))
                .andExpect(flash().attributeExists("error"));
        Employee e = employees.findByEmployeeCode("EMP003").orElseThrow();
        Attendance a = attendance.findByEmployeeIdAndAttendanceDate(e.getId(), LocalDate.now()).orElseThrow();
        assertThat(a.getCheckIn()).isNotNull();
        assertThat(a.getStatus()).isIn(AttendanceStatus.PRESENT, AttendanceStatus.LATE);
    }

    @Test
    void passwordPolicyRequiresLengthLetterAndDigit() {
        assertThat(PasswordPolicy.validate("short1")).isNotNull();
        assertThat(PasswordPolicy.validate("onlyletters")).isNotNull();
        assertThat(PasswordPolicy.validate("12345678")).isNotNull();
        assertThat(PasswordPolicy.validate("Valid1234")).isNull();
    }
}
