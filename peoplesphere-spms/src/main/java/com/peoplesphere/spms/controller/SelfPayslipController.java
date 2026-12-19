package com.peoplesphere.spms.controller;

import com.peoplesphere.spms.security.CurrentUserService;
import com.peoplesphere.spms.service.PayrollService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/my/payslips")
public class SelfPayslipController {
    private final CurrentUserService currentUser;
    private final PayrollService payroll;

    public SelfPayslipController(CurrentUserService currentUser, PayrollService payroll) {
        this.currentUser = currentUser; this.payroll = payroll;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("page", payroll.mine(currentUser.principal().getEmployeeId(), page));
        model.addAttribute("path", "/my/payslips");
        model.addAttribute("qs", "");
        return "employee/payslips";
    }

    /** Ownership check inside the service: another employee's payslip id yields 403. */
    @GetMapping("/{id}")
    public String payslip(@PathVariable Long id, Model model) {
        model.addAttribute("payslip", payroll.getForEmployee(id, currentUser.principal().getEmployeeId()));
        model.addAttribute("backUrl", "/my/payslips");
        return "employee/payslip";
    }
}
