package com.peoplesphere.spms.controller;

import com.peoplesphere.spms.dto.PayrollGenerateForm;
import com.peoplesphere.spms.enums.PaymentStatus;
import com.peoplesphere.spms.exception.BusinessException;
import com.peoplesphere.spms.security.CurrentUserService;
import com.peoplesphere.spms.service.DepartmentService;
import com.peoplesphere.spms.service.EmployeeService;
import com.peoplesphere.spms.service.PayrollService;
import com.peoplesphere.spms.util.QueryStrings;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

@Controller
@RequestMapping("/hr/payroll")
@PreAuthorize("hasRole('HR')")
public class HrPayrollController {
    private final PayrollService payroll;
    private final EmployeeService employees;
    private final DepartmentService departments;
    private final CurrentUserService currentUser;

    @Value("${spms.payroll.default-tax-percent:0.00}") private BigDecimal defaultTax;

    public HrPayrollController(PayrollService payroll, EmployeeService employees, DepartmentService departments, CurrentUserService currentUser) {
        this.payroll = payroll; this.employees = employees; this.departments = departments; this.currentUser = currentUser;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String month, @RequestParam(required = false) PaymentStatus status,
                       @RequestParam(required = false) Long departmentId, @RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        Integer y = null, m = null;
        if (month != null && !month.isBlank()) {
            try { YearMonth ym = YearMonth.parse(month); y = ym.getYear(); m = ym.getMonthValue(); }
            catch (DateTimeParseException ex) { model.addAttribute("error", "Month filter must be in yyyy-MM format."); }
        }
        model.addAttribute("page", payroll.search(y, m, status, departmentId, q, page));
        model.addAttribute("month", month); model.addAttribute("status", status); model.addAttribute("q", q);
        model.addAttribute("departmentId", departmentId);
        model.addAttribute("departments", departments.all());
        model.addAttribute("statuses", PaymentStatus.values());
        model.addAttribute("path", "/hr/payroll");
        model.addAttribute("qs", QueryStrings.build("month", month, "status", status, "departmentId", departmentId, "q", q));
        return "hr/payroll";
    }

    @GetMapping("/generate")
    public String generateForm(Model model) {
        PayrollGenerateForm f = new PayrollGenerateForm();
        f.setPeriod(YearMonth.now().toString());
        f.setTaxPercent(defaultTax);
        generateModel(model, f);
        return "hr/payroll-generate";
    }

    @PostMapping("/generate")
    public String generate(@Valid @ModelAttribute("form") PayrollGenerateForm form, BindingResult br, Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                String msg = payroll.generate(form, currentUser.employee());
                ra.addFlashAttribute("success", msg);
                return "redirect:/hr/payroll?month=" + form.getPeriod();
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        generateModel(model, form);
        return "hr/payroll-generate";
    }

    @PostMapping("/{id}/mark-paid")
    public String markPaid(@PathVariable Long id, RedirectAttributes ra) {
        payroll.markPaid(id, currentUser.employee());
        ra.addFlashAttribute("success", "Payroll marked as paid.");
        return "redirect:/hr/payroll";
    }

    @GetMapping("/{id}")
    public String payslip(@PathVariable Long id, Model model) {
        model.addAttribute("payslip", payroll.getForHr(id));
        model.addAttribute("backUrl", "/hr/payroll");
        return "employee/payslip";
    }

    private void generateModel(Model model, PayrollGenerateForm f) {
        model.addAttribute("form", f);
        model.addAttribute("employees", employees.activeEmployees());
        model.addAttribute("maxPeriod", YearMonth.now().toString());
    }
}
