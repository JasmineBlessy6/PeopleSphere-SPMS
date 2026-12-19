package com.peoplesphere.spms.service;

import com.peoplesphere.spms.dto.PayrollGenerateForm;
import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.entity.Payroll;
import com.peoplesphere.spms.enums.EmploymentStatus;
import com.peoplesphere.spms.enums.NotificationType;
import com.peoplesphere.spms.enums.PaymentStatus;
import com.peoplesphere.spms.exception.BusinessException;
import com.peoplesphere.spms.exception.ResourceNotFoundException;
import com.peoplesphere.spms.repository.EmployeeRepository;
import com.peoplesphere.spms.repository.PayrollRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Optional;

/**
 * Net Salary = Basic + Allowances + Bonuses - Deductions - Tax, where Tax = (Basic + Allowances + Bonuses) x tax%.
 * The tax percentage is entered by HR for each run. No statutory tax slabs are implemented and this
 * application makes no claim of legal or statutory payroll compliance.
 */
@Service
public class PayrollService {
    private final PayrollRepository payrolls;
    private final EmployeeRepository employees;
    private final NotificationService notifications;
    private final AuditService audit;
    private final Clock clock;

    public PayrollService(PayrollRepository payrolls, EmployeeRepository employees, NotificationService notifications,
                          AuditService audit, Clock clock) {
        this.payrolls = payrolls; this.employees = employees; this.notifications = notifications; this.audit = audit; this.clock = clock;
    }

    /** Pure calculation (no persistence, no duplicate check). */
    public Payroll buildPayroll(Employee e, YearMonth period, BigDecimal allowances, BigDecimal bonuses,
                                BigDecimal deductions, BigDecimal taxPercent, Employee actor) {
        BigDecimal basic = e.getBasicSalary().setScale(2, RoundingMode.HALF_UP);
        BigDecimal allow = allowances.setScale(2, RoundingMode.HALF_UP);
        BigDecimal bonus = bonuses.setScale(2, RoundingMode.HALF_UP);
        BigDecimal ded = deductions.setScale(2, RoundingMode.HALF_UP);
        BigDecimal pct = taxPercent.setScale(2, RoundingMode.HALF_UP);
        BigDecimal gross = basic.add(allow).add(bonus);
        BigDecimal tax = gross.multiply(pct).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal net = gross.subtract(ded).subtract(tax);

        Payroll p = new Payroll();
        p.setEmployee(e); p.setPayYear(period.getYear()); p.setPayMonth(period.getMonthValue());
        p.setBasicSalary(basic); p.setAllowances(allow); p.setBonuses(bonus); p.setDeductions(ded);
        p.setTaxPercent(pct); p.setTaxAmount(tax); p.setNetSalary(net);
        p.setPaymentStatus(PaymentStatus.PENDING);
        p.setGeneratedAt(LocalDateTime.now(clock)); p.setGeneratedBy(actor);
        return p;
    }

    /** Result message e.g. "Generated 5 payslip(s); skipped 1 existing." */
    @Transactional
    public String generate(PayrollGenerateForm f, Employee actor) {
        YearMonth period = YearMonth.parse(f.getPeriod());
        if (period.isAfter(YearMonth.now(clock))) throw new BusinessException("Payroll cannot be generated for a future month.");

        if (f.getEmployeeId() != null) {
            Employee e = employees.findById(f.getEmployeeId()).orElseThrow(() -> new BusinessException("Selected employee does not exist."));
            if (payrolls.existsByEmployeeIdAndPayYearAndPayMonth(e.getId(), period.getYear(), period.getMonthValue())) {
                throw new BusinessException("Payroll for " + e.getEmployeeCode() + " already exists for " + period + ".");
            }
            if (e.getDateOfJoining().isAfter(period.atEndOfMonth())) throw new BusinessException(e.getFullName() + " had not joined by " + period + ".");
            Payroll p = save(e, period, f, actor);
            audit.log(actor, "PAYROLL_GENERATED", "Payroll", p.getId(), "Generated payroll " + period + " for " + e.getEmployeeCode());
            return "Generated payroll for " + e.getFullName() + " (" + p.getPeriodLabel() + ").";
        }

        int created = 0, skipped = 0;
        for (Employee e : employees.findByStatusOrderByFullNameAsc(EmploymentStatus.ACTIVE)) {
            if (e.getDateOfJoining().isAfter(period.atEndOfMonth())) { skipped++; continue; }
            if (payrolls.existsByEmployeeIdAndPayYearAndPayMonth(e.getId(), period.getYear(), period.getMonthValue())) { skipped++; continue; }
            save(e, period, f, actor);
            created++;
        }
        if (created == 0) throw new BusinessException("No payroll was generated: all eligible employees already have payroll for " + period + ".");
        audit.log(actor, "PAYROLL_GENERATED", "Payroll", null, "Generated " + created + " payslip(s) for " + period + " (" + skipped + " skipped)");
        return "Generated " + created + " payslip(s) for " + period + "; skipped " + skipped + " (already generated or not yet joined).";
    }

    private Payroll save(Employee e, YearMonth period, PayrollGenerateForm f, Employee actor) {
        Payroll p = buildPayroll(e, period, f.getAllowances(), f.getBonuses(), f.getDeductions(), f.getTaxPercent(), actor);
        if (p.getNetSalary().signum() < 0) {
            throw new BusinessException("Net salary would be negative for " + e.getEmployeeCode() + ". Reduce the deductions or tax percentage.");
        }
        payrolls.save(p);
        notifications.send(e, NotificationType.PAYROLL, "Payslip published",
                "Your payslip for " + p.getPeriodLabel() + " is now available.", "/my/payslips/" + p.getId());
        return p;
    }

    @Transactional
    public Payroll markPaid(Long id, Employee actor) {
        Payroll p = getForHr(id);
        if (p.getPaymentStatus() == PaymentStatus.PAID) throw new BusinessException("This payroll is already marked as paid.");
        p.setPaymentStatus(PaymentStatus.PAID);
        p.setPaymentDate(LocalDate.now(clock));
        notifications.send(p.getEmployee(), NotificationType.PAYROLL, "Salary paid",
                "Your salary for " + p.getPeriodLabel() + " has been marked as paid.", "/my/payslips/" + p.getId());
        audit.log(actor, "PAYROLL_PAID", "Payroll", p.getId(), "Marked payroll " + p.getPayPeriod() + " of " + p.getEmployee().getEmployeeCode() + " as paid");
        return p;
    }

    @Transactional(readOnly = true)
    public Payroll getForHr(Long id) { return payrolls.findById(id).orElseThrow(() -> new ResourceNotFoundException("Payroll record not found")); }

    /** Employee-only access: the payslip must belong to the requesting employee. */
    @Transactional(readOnly = true)
    public Payroll getForEmployee(Long id, Long employeeId) {
        Payroll p = payrolls.findById(id).orElseThrow(() -> new ResourceNotFoundException("Payslip not found"));
        if (!p.getEmployee().getId().equals(employeeId)) throw new AccessDeniedException("Not your payslip");
        return p;
    }

    @Transactional(readOnly = true)
    public Page<Payroll> search(Integer year, Integer month, PaymentStatus status, Long deptId, String q, int page) {
        return payrolls.search(year, month, status, deptId, q == null ? "" : q.trim(), PageRequest.of(Math.max(page, 0), 10));
    }

    @Transactional(readOnly = true)
    public Page<Payroll> mine(Long employeeId, int page) {
        return payrolls.findByEmployeeIdOrderByPayYearDescPayMonthDesc(employeeId, PageRequest.of(Math.max(page, 0), 10));
    }

    @Transactional(readOnly = true)
    public Optional<Payroll> latest(Long employeeId) { return payrolls.findFirstByEmployeeIdOrderByPayYearDescPayMonthDesc(employeeId); }

    @Transactional(readOnly = true)
    public BigDecimal totalNet(YearMonth ym) { return payrolls.sumNetForPeriod(ym.getYear(), ym.getMonthValue()); }
}
