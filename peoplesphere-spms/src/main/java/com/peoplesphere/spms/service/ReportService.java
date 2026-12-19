package com.peoplesphere.spms.service;

import com.peoplesphere.spms.dto.ReportFilter;
import com.peoplesphere.spms.entity.Attendance;
import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.entity.LeaveRequest;
import com.peoplesphere.spms.entity.Payroll;
import com.peoplesphere.spms.enums.*;
import com.peoplesphere.spms.exception.BusinessException;
import com.peoplesphere.spms.repository.*;
import com.peoplesphere.spms.util.Formatters;
import com.peoplesphere.spms.util.ReportTable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

/** Builds every report as a generic table (shown in HTML, printed, or exported as CSV). HR-only (see controller). */
@Service
public class ReportService {
    private final EmployeeRepository employees;
    private final DepartmentRepository departments;
    private final AttendanceRepository attendance;
    private final LeaveRequestRepository leaves;
    private final PayrollRepository payrolls;
    private final Formatters fmt;
    private final Clock clock;

    public ReportService(EmployeeRepository employees, DepartmentRepository departments, AttendanceRepository attendance,
                         LeaveRequestRepository leaves, PayrollRepository payrolls, Formatters fmt, Clock clock) {
        this.employees = employees; this.departments = departments; this.attendance = attendance;
        this.leaves = leaves; this.payrolls = payrolls; this.fmt = fmt; this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ReportTable build(ReportType type, ReportFilter f) {
        return switch (type) {
            case EMPLOYEES -> employeeReport(f);
            case DEPARTMENTS -> departmentReport(f);
            case ATTENDANCE_DAILY -> dailyAttendance(f);
            case ATTENDANCE_MONTHLY -> monthlyAttendance(f);
            case LEAVE_SUMMARY -> leaveSummary(f);
            case LEAVE_PENDING -> pendingLeaves(f);
            case PAYROLL -> payrollReport(f);
        };
    }

    private boolean matches(Employee e, ReportFilter f) {
        if (f.getDepartmentId() != null && (e.getDepartment() == null || !f.getDepartmentId().equals(e.getDepartment().getId()))) return false;
        String q = f.getQ().toLowerCase();
        return q.isEmpty() || e.getFullName().toLowerCase().contains(q) || e.getEmployeeCode().toLowerCase().contains(q) || e.getEmail().toLowerCase().contains(q);
    }

    private String dept(Employee e) { return e.getDepartment() == null ? "—" : e.getDepartment().getName(); }

    private YearMonth month(ReportFilter f) {
        if (f.getMonth() == null || f.getMonth().isBlank()) return YearMonth.now(clock);
        try { return YearMonth.parse(f.getMonth()); } catch (DateTimeParseException ex) { throw new BusinessException("Month must be in yyyy-MM format."); }
    }

    private ReportTable employeeReport(ReportFilter f) {
        EmploymentStatus status = null;
        if (f.getStatus() != null && !f.getStatus().isBlank()) {
            try { status = EmploymentStatus.valueOf(f.getStatus()); } catch (IllegalArgumentException ex) { throw new BusinessException("Unknown status filter."); }
        }
        final EmploymentStatus st = status;
        List<Employee> list = employees.findAllByOrderByFullNameAsc().stream()
                .filter(e -> matches(e, f)).filter(e -> st == null || e.getStatus() == st).toList();
        ReportTable t = new ReportTable("Employee Report", list.size() + " employee(s)",
                List.of("Employee ID", "Name", "Email", "Phone", "Department", "Designation", "Joined", "Role", "Status", "Basic Salary"));
        for (Employee e : list) {
            t.addRow(e.getEmployeeCode(), e.getFullName(), e.getEmail(), e.getPhone(), dept(e), e.getDesignation(),
                    fmt.date(e.getDateOfJoining()), e.getUser() == null ? "" : e.getUser().getRole().getLabel(),
                    e.getStatus().getLabel(), fmt.money(e.getBasicSalary()));
        }
        return t;
    }

    private ReportTable departmentReport(ReportFilter f) {
        var list = departments.search(f.getQ());
        ReportTable t = new ReportTable("Department Report", list.size() + " department(s)",
                List.of("Department", "Description", "Head", "Active Employees", "Total Records"));
        for (var d : list) {
            t.addRow(d.getName(), d.getDescription(), d.getHead() == null ? "—" : d.getHead().getFullName(),
                    String.valueOf(employees.countByDepartmentIdAndStatus(d.getId(), EmploymentStatus.ACTIVE)),
                    String.valueOf(employees.countByDepartmentId(d.getId())));
        }
        return t;
    }

    private ReportTable dailyAttendance(ReportFilter f) {
        LocalDate date = f.getDate() == null ? LocalDate.now(clock) : f.getDate();
        Map<Long, Attendance> byEmp = attendance.findByAttendanceDate(date).stream()
                .collect(Collectors.toMap(a -> a.getEmployee().getId(), a -> a, (a, b) -> a));
        ReportTable t = new ReportTable("Daily Attendance Report", "Date: " + fmt.date(date),
                List.of("Employee ID", "Name", "Department", "Status", "Check-in", "Check-out", "Hours"));
        for (Employee e : employees.findByStatusOrderByFullNameAsc(EmploymentStatus.ACTIVE)) {
            if (!matches(e, f) || e.getDateOfJoining().isAfter(date)) continue;
            Attendance a = byEmp.get(e.getId());
            String status;
            if (a != null) status = a.getStatus().getLabel();
            else if (leaves.existsByEmployeeIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(e.getId(), LeaveStatus.APPROVED, date, date)) status = "On Leave";
            else status = "Not marked";
            t.addRow(e.getEmployeeCode(), e.getFullName(), dept(e), status,
                    a == null ? "" : fmt.time(a.getCheckIn()), a == null ? "" : fmt.time(a.getCheckOut()),
                    a == null || a.getWorkHours() == null ? "" : a.getWorkHours().toPlainString());
        }
        return t;
    }

    private ReportTable monthlyAttendance(ReportFilter f) {
        YearMonth ym = month(f);
        Map<Long, List<Attendance>> byEmp = attendance.findByAttendanceDateBetween(ym.atDay(1), ym.atEndOfMonth()).stream()
                .collect(Collectors.groupingBy(a -> a.getEmployee().getId()));
        ReportTable t = new ReportTable("Monthly Attendance Report", "Month: " + ym,
                List.of("Employee ID", "Name", "Department", "Present", "Late", "Half Day", "Absent", "Total Hours"));
        for (Employee e : employees.findAllByOrderByFullNameAsc()) {
            List<Attendance> recs = byEmp.get(e.getId());
            if (!matches(e, f) || (recs == null && !e.isActive())) continue;
            recs = recs == null ? List.of() : recs;
            long p = recs.stream().filter(a -> a.getStatus() == AttendanceStatus.PRESENT).count();
            long l = recs.stream().filter(a -> a.getStatus() == AttendanceStatus.LATE).count();
            long h = recs.stream().filter(a -> a.getStatus() == AttendanceStatus.HALF_DAY).count();
            long ab = recs.stream().filter(a -> a.getStatus() == AttendanceStatus.ABSENT).count();
            BigDecimal hours = recs.stream().map(Attendance::getWorkHours).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            t.addRow(e.getEmployeeCode(), e.getFullName(), dept(e), String.valueOf(p), String.valueOf(l), String.valueOf(h), String.valueOf(ab), hours.toPlainString());
        }
        return t;
    }

    private ReportTable leaveSummary(ReportFilter f) {
        LocalDate from = f.getFrom() == null ? LocalDate.now(clock).withDayOfYear(1) : f.getFrom();
        LocalDate to = f.getTo() == null ? LocalDate.of(from.getYear(), 12, 31) : f.getTo();
        if (to.isBefore(from)) throw new BusinessException("The 'to' date cannot be before the 'from' date.");
        Map<Long, List<LeaveRequest>> byEmp = leaves.findOverlappingRange(from, to).stream()
                .collect(Collectors.groupingBy(l -> l.getEmployee().getId()));
        ReportTable t = new ReportTable("Leave Summary", "Requests overlapping " + fmt.date(from) + " – " + fmt.date(to) + " (approved days per type)",
                List.of("Employee ID", "Name", "Department", "Casual", "Sick", "Earned", "Unpaid", "Pending Requests", "Rejected Requests"));
        for (Employee e : employees.findAllByOrderByFullNameAsc()) {
            List<LeaveRequest> recs = byEmp.get(e.getId());
            if (recs == null || !matches(e, f)) continue;
            t.addRow(e.getEmployeeCode(), e.getFullName(), dept(e),
                    String.valueOf(days(recs, LeaveType.CASUAL)), String.valueOf(days(recs, LeaveType.SICK)),
                    String.valueOf(days(recs, LeaveType.EARNED)), String.valueOf(days(recs, LeaveType.UNPAID)),
                    String.valueOf(recs.stream().filter(r -> r.getStatus() == LeaveStatus.PENDING).count()),
                    String.valueOf(recs.stream().filter(r -> r.getStatus() == LeaveStatus.REJECTED).count()));
        }
        return t;
    }

    private int days(List<LeaveRequest> recs, LeaveType type) {
        return recs.stream().filter(r -> r.getStatus() == LeaveStatus.APPROVED && r.getLeaveType() == type).mapToInt(LeaveRequest::getDays).sum();
    }

    private ReportTable pendingLeaves(ReportFilter f) {
        ReportTable t = new ReportTable("Pending Leave Report", "All requests awaiting a decision",
                List.of("Employee ID", "Name", "Department", "Leave Type", "From", "To", "Working Days", "Applied On", "Reason"));
        for (LeaveRequest r : leaves.findByStatusOrderByAppliedAtAsc(LeaveStatus.PENDING)) {
            if (!matches(r.getEmployee(), f)) continue;
            t.addRow(r.getEmployee().getEmployeeCode(), r.getEmployee().getFullName(), dept(r.getEmployee()), r.getLeaveType().getLabel(),
                    fmt.date(r.getStartDate()), fmt.date(r.getEndDate()), String.valueOf(r.getDays()), fmt.dateTime(r.getAppliedAt()), r.getReason());
        }
        return t;
    }

    private ReportTable payrollReport(ReportFilter f) {
        YearMonth ym = month(f);
        BigDecimal total = BigDecimal.ZERO;
        List<Payroll> list = payrolls.findByPayYearAndPayMonthOrderByEmployeeFullNameAsc(ym.getYear(), ym.getMonthValue()).stream()
                .filter(p -> matches(p.getEmployee(), f)).toList();
        for (Payroll p : list) total = total.add(p.getNetSalary());
        ReportTable t = new ReportTable("Monthly Payroll Report", "Period: " + ym + " — total net payable " + fmt.money(total),
                List.of("Employee ID", "Name", "Department", "Basic", "Allowances", "Bonuses", "Deductions", "Tax", "Net Salary", "Status", "Paid On"));
        for (Payroll p : list) {
            t.addRow(p.getEmployee().getEmployeeCode(), p.getEmployee().getFullName(), dept(p.getEmployee()),
                    fmt.money(p.getBasicSalary()), fmt.money(p.getAllowances()), fmt.money(p.getBonuses()), fmt.money(p.getDeductions()),
                    fmt.money(p.getTaxAmount()), fmt.money(p.getNetSalary()), p.getPaymentStatus().getLabel(),
                    p.getPaymentDate() == null ? "" : fmt.date(p.getPaymentDate()));
        }
        return t;
    }
}
