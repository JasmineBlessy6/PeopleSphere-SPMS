package com.peoplesphere.spms.config;

import com.peoplesphere.spms.dto.LeaveApplyForm;
import com.peoplesphere.spms.entity.*;
import com.peoplesphere.spms.enums.*;
import com.peoplesphere.spms.repository.*;
import com.peoplesphere.spms.service.AuditService;
import com.peoplesphere.spms.service.LeaveService;
import com.peoplesphere.spms.service.NotificationService;
import com.peoplesphere.spms.service.PayrollService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * LOCAL DEVELOPMENT ONLY. Creates demo departments, accounts and sample data when the database is empty.
 * Passwords are BCrypt-hashed; the plain demo password comes from configuration (spms.demo.password).
 * Disable with spms.demo.enabled=false.
 */
@Component
@ConditionalOnProperty(name = "spms.demo.enabled", havingValue = "true")
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository users;
    private final EmployeeRepository employees;
    private final DepartmentRepository departments;
    private final AttendanceRepository attendance;
    private final LeaveRequestRepository leaveRequests;
    private final LeaveBalanceRepository leaveBalances;
    private final PayrollRepository payrolls;
    private final PasswordEncoder encoder;
    private final LeaveService leaveService;
    private final PayrollService payrollService;
    private final NotificationService notifications;
    private final AuditService audit;
    private final Clock clock;

    @Value("${spms.demo.password}") private String demoPassword;

    public DataInitializer(UserRepository users, EmployeeRepository employees, DepartmentRepository departments,
                           AttendanceRepository attendance, LeaveRequestRepository leaveRequests, LeaveBalanceRepository leaveBalances,
                           PayrollRepository payrolls, PasswordEncoder encoder, LeaveService leaveService, PayrollService payrollService,
                           NotificationService notifications, AuditService audit, Clock clock) {
        this.users = users; this.employees = employees; this.departments = departments; this.attendance = attendance;
        this.leaveRequests = leaveRequests; this.leaveBalances = leaveBalances; this.payrolls = payrolls; this.encoder = encoder;
        this.leaveService = leaveService; this.payrollService = payrollService; this.notifications = notifications;
        this.audit = audit; this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.count() > 0) return;
        log.warn("Seeding DEMO data (local development only). Disable with spms.demo.enabled=false");

        Department hrDept = departments.save(new Department("Human Resources", "People operations, hiring and payroll"));
        Department eng = departments.save(new Department("Engineering", "Product development and quality"));
        Department fin = departments.save(new Department("Finance", "Accounts, budgeting and compliance"));
        Department mkt = departments.save(new Department("Marketing", "Brand, campaigns and growth"));

        Employee hr1 = person("HR001", "Priya Sharma", "priya.sharma@peoplesphere.example", "+91 90000 00001", hrDept, "HR Manager", LocalDate.of(1988, 4, 12), LocalDate.of(2019, 6, 3), "90000", Role.HR);
        Employee hr2 = person("HR002", "Arjun Mehta", "arjun.mehta@peoplesphere.example", "+91 90000 00002", hrDept, "HR Executive", LocalDate.of(1991, 9, 21), LocalDate.of(2021, 2, 15), "65000", Role.HR);
        Employee e1 = person("EMP001", "Rahul Verma", "rahul.verma@peoplesphere.example", "+91 90000 00003", eng, "Software Engineer", LocalDate.of(1995, 1, 30), LocalDate.of(2022, 7, 11), "70000", Role.EMPLOYEE);
        Employee e2 = person("EMP002", "Ananya Iyer", "ananya.iyer@peoplesphere.example", "+91 90000 00004", fin, "Accounts Executive", LocalDate.of(1996, 11, 5), LocalDate.of(2023, 1, 9), "48000", Role.EMPLOYEE);
        Employee e3 = person("EMP003", "Karthik Raj", "karthik.raj@peoplesphere.example", "+91 90000 00005", mkt, "Marketing Associate", LocalDate.of(1997, 6, 17), LocalDate.of(2023, 8, 21), "42000", Role.EMPLOYEE);
        hrDept.setHead(hr1); eng.setHead(e1); fin.setHead(e2); mkt.setHead(e3);

        List<Employee> all = List.of(hr1, hr2, e1, e2, e3);
        int year = LocalDate.now(clock).getYear();
        for (Employee e : all) leaveService.ensureBalances(e, year);

        seedAttendance(all);
        seedPayroll(all, hr1);

        // A pending leave request from EMP001 (flows through the real service: balance reservation + notifications).
        LocalDate start = LocalDate.now(clock).plusDays(10);
        while (start.getDayOfWeek() == DayOfWeek.SATURDAY || start.getDayOfWeek() == DayOfWeek.SUNDAY) start = start.plusDays(1);
        LeaveApplyForm form = new LeaveApplyForm();
        form.setLeaveType(LeaveType.CASUAL); form.setStartDate(start); form.setEndDate(start); form.setReason("Family function");
        leaveService.apply(e1, form);

        // A past approved sick leave for EMP002 (history + balance consumption).
        LocalDate past = LocalDate.now(clock).minusDays(20);
        while (past.getDayOfWeek() == DayOfWeek.SATURDAY || past.getDayOfWeek() == DayOfWeek.SUNDAY) past = past.minusDays(1);
        if (past.getYear() == year) {
            LeaveRequest r = new LeaveRequest();
            r.setEmployee(e2); r.setLeaveType(LeaveType.SICK); r.setStartDate(past); r.setEndDate(past); r.setDays(1);
            r.setReason("Fever"); r.setStatus(LeaveStatus.APPROVED); r.setAppliedAt(past.minusDays(1).atTime(10, 0));
            r.setReviewedBy(hr1); r.setReviewedAt(past.minusDays(1).atTime(15, 0)); r.setReviewComment("Get well soon");
            leaveRequests.save(r);
            leaveBalances.findByEmployeeIdAndLeaveTypeAndBalanceYear(e2.getId(), LeaveType.SICK, year).ifPresent(b -> b.setUsedDays(b.getUsedDays() + 1));
        }

        for (Employee e : all) {
            notifications.send(e, NotificationType.SYSTEM, "Welcome to PeopleSphere", "Your demo account " + e.getEmployeeCode() + " is ready.", "/profile");
        }
        audit.log(hr1, "DEMO_DATA_INITIALISED", "System", null, "Demo data created for local development");
        log.warn("Demo accounts: HR001, HR002 (HR) and EMP001, EMP002, EMP003 (EMPLOYEE). See README for the demo password.");
    }

    private Employee person(String code, String name, String email, String phone, Department dept, String designation,
                            LocalDate dob, LocalDate joined, String salary, Role role) {
        Employee e = new Employee();
        e.setEmployeeCode(code); e.setFullName(name); e.setEmail(email); e.setPhone(phone);
        e.setAddress("Chennai, Tamil Nadu"); e.setDateOfBirth(dob); e.setDepartment(dept); e.setDesignation(designation);
        e.setDateOfJoining(joined); e.setBasicSalary(new BigDecimal(salary)); e.setStatus(EmploymentStatus.ACTIVE);
        employees.save(e);
        User u = new User(code, encoder.encode(demoPassword), role, e);
        users.save(u);
        e.setUser(u);
        return e;
    }

    private void seedAttendance(List<Employee> all) {
        Random rnd = new Random(42);
        LocalDate today = LocalDate.now(clock);
        List<Attendance> batch = new ArrayList<>();
        for (LocalDate d = today.minusDays(150); d.isBefore(today); d = d.plusDays(1)) {
            if (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) continue;
            for (Employee e : all) {
                if (e.getDateOfJoining().isAfter(d)) continue;
                int roll = rnd.nextInt(100);
                Attendance a;
                if (roll < 6) {
                    a = new Attendance(e, d, AttendanceStatus.ABSENT);
                    a.setRemarks("No check-in recorded");
                } else if (roll < 12) {
                    a = new Attendance(e, d, AttendanceStatus.HALF_DAY);
                    a.setCheckIn(d.atTime(9, 5 + rnd.nextInt(20))); a.setCheckOut(d.atTime(12, 50 + rnd.nextInt(9)));
                    a.setWorkHours(hours(a));
                } else if (roll < 24) {
                    a = new Attendance(e, d, AttendanceStatus.LATE);
                    a.setCheckIn(d.atTime(9, 40 + rnd.nextInt(20))); a.setCheckOut(d.atTime(18, rnd.nextInt(30)));
                    a.setWorkHours(hours(a));
                } else {
                    a = new Attendance(e, d, AttendanceStatus.PRESENT);
                    a.setCheckIn(d.atTime(8, 45 + rnd.nextInt(15))); a.setCheckOut(d.atTime(17, 30 + rnd.nextInt(30)));
                    a.setWorkHours(hours(a));
                }
                batch.add(a);
            }
        }
        attendance.saveAll(batch);
    }

    private BigDecimal hours(Attendance a) {
        long minutes = Duration.between(a.getCheckIn(), a.getCheckOut()).toMinutes();
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, java.math.RoundingMode.HALF_UP);
    }

    private void seedPayroll(List<Employee> all, Employee actor) {
        YearMonth now = YearMonth.now(clock);
        for (int back = 3; back >= 1; back--) {
            YearMonth ym = now.minusMonths(back);
            for (Employee e : all) {
                if (e.getDateOfJoining().isAfter(ym.atEndOfMonth())) continue;
                Payroll p = payrollService.buildPayroll(e, ym, new BigDecimal("2500.00"), back == 1 ? new BigDecimal("1000.00") : BigDecimal.ZERO,
                        new BigDecimal("500.00"), new BigDecimal("5.00"), actor);
                p.setPaymentStatus(PaymentStatus.PAID);
                p.setPaymentDate(ym.atEndOfMonth());
                payrolls.save(p);
            }
        }
    }
}
