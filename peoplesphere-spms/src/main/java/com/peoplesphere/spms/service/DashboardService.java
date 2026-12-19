package com.peoplesphere.spms.service;

import com.peoplesphere.spms.entity.Department;
import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.enums.AttendanceStatus;
import com.peoplesphere.spms.enums.EmploymentStatus;
import com.peoplesphere.spms.enums.LeaveStatus;
import com.peoplesphere.spms.repository.AttendanceRepository;
import com.peoplesphere.spms.repository.DepartmentRepository;
import com.peoplesphere.spms.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;

/** Builds live dashboard data from the database. Chart data goes into the "charts" map (plain lists only). */
@Service
public class DashboardService {
    private static final List<AttendanceStatus> WORKED = List.of(AttendanceStatus.PRESENT, AttendanceStatus.LATE, AttendanceStatus.HALF_DAY);

    private final EmployeeRepository employees;
    private final DepartmentRepository departments;
    private final AttendanceRepository attendance;
    private final LeaveService leaveService;
    private final PayrollService payrollService;
    private final AuditService audit;
    private final Clock clock;

    public DashboardService(EmployeeRepository employees, DepartmentRepository departments, AttendanceRepository attendance,
                            LeaveService leaveService, PayrollService payrollService, AuditService audit, Clock clock) {
        this.employees = employees; this.departments = departments; this.attendance = attendance;
        this.leaveService = leaveService; this.payrollService = payrollService; this.audit = audit; this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> hrSummary() {
        LocalDate today = LocalDate.now(clock);
        YearMonth now = YearMonth.now(clock);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalEmployees", employees.countByStatus(EmploymentStatus.ACTIVE));
        m.put("totalDepartments", departments.count());
        m.put("presentToday", attendance.countByAttendanceDateAndStatusIn(today, WORKED));
        m.put("pendingLeaves", leaveService.pendingCount());
        m.put("payrollTotal", payrollService.totalNet(now));
        m.put("payrollMonthLabel", now.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + now.getYear());
        m.put("recentActivity", audit.recent());
        m.put("pendingApprovals", leaveService.allPending().stream().limit(5).toList());
        return m;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> hrCharts() {
        Map<String, Object> c = new LinkedHashMap<>();

        List<String> deptLabels = new ArrayList<>();
        List<Long> deptCounts = new ArrayList<>();
        for (Department d : departments.findAllByOrderByNameAsc()) {
            deptLabels.add(d.getName());
            deptCounts.add(employees.countByDepartmentIdAndStatus(d.getId(), EmploymentStatus.ACTIVE));
        }
        c.put("deptLabels", deptLabels); c.put("deptCounts", deptCounts);

        YearMonth now = YearMonth.now(clock);
        List<String> months = new ArrayList<>();
        List<Long> present = new ArrayList<>(), late = new ArrayList<>(), absent = new ArrayList<>();
        List<Double> payroll = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = now.minusMonths(i);
            months.add(ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + ym.getYear());
            LocalDate from = ym.atDay(1), to = ym.atEndOfMonth();
            present.add(attendance.countByAttendanceDateBetweenAndStatusIn(from, to, List.of(AttendanceStatus.PRESENT, AttendanceStatus.HALF_DAY)));
            late.add(attendance.countByAttendanceDateBetweenAndStatusIn(from, to, List.of(AttendanceStatus.LATE)));
            absent.add(attendance.countByAttendanceDateBetweenAndStatusIn(from, to, List.of(AttendanceStatus.ABSENT)));
            BigDecimal total = payrollService.totalNet(ym);
            payroll.add(total.doubleValue());
        }
        c.put("months", months); c.put("present", present); c.put("late", late); c.put("absent", absent); c.put("payroll", payroll);

        Map<LeaveStatus, Long> stats = leaveService.statusStatistics();
        List<String> leaveLabels = new ArrayList<>();
        List<Long> leaveCounts = new ArrayList<>();
        for (LeaveStatus s : LeaveStatus.values()) { leaveLabels.add(s.getLabel()); leaveCounts.add(stats.get(s)); }
        c.put("leaveLabels", leaveLabels); c.put("leaveCounts", leaveCounts);
        return c;
    }

    @Transactional(readOnly = true)
    public Employee employeeById(Long id) { return employees.findById(id).orElseThrow(); }
}
