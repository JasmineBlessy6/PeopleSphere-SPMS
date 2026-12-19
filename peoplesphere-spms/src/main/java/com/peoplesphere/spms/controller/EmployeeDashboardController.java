package com.peoplesphere.spms.controller;

import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.security.CurrentUserService;
import com.peoplesphere.spms.service.AttendanceService;
import com.peoplesphere.spms.service.LeaveService;
import com.peoplesphere.spms.service.NotificationService;
import com.peoplesphere.spms.service.PayrollService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;

/** Personal dashboard. Available to EMPLOYEE and HR (an HR administrator is also an employee). */
@Controller
public class EmployeeDashboardController {
    private final CurrentUserService currentUser;
    private final AttendanceService attendance;
    private final LeaveService leaves;
    private final PayrollService payroll;
    private final NotificationService notifications;

    public EmployeeDashboardController(CurrentUserService currentUser, AttendanceService attendance, LeaveService leaves,
                                       PayrollService payroll, NotificationService notifications) {
        this.currentUser = currentUser; this.attendance = attendance; this.leaves = leaves; this.payroll = payroll; this.notifications = notifications;
    }

    @GetMapping("/employee/dashboard")
    public String dashboard(Model model) {
        Employee e = currentUser.employee();
        model.addAttribute("employee", e);
        model.addAttribute("today", attendance.today(e.getId()).orElse(null));
        model.addAttribute("balances", leaves.ensureBalances(e, LocalDate.now().getYear()));
        model.addAttribute("pendingLeaves", leaves.myPending(e.getId()));
        model.addAttribute("latestPayslip", payroll.latest(e.getId()).orElse(null));
        model.addAttribute("recentNotifications", notifications.recent(e.getId()));
        return "employee/dashboard";
    }
}
