package com.peoplesphere.spms.controller;

import com.peoplesphere.spms.dto.EmployeeForm;
import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.enums.EmploymentStatus;
import com.peoplesphere.spms.enums.Role;
import com.peoplesphere.spms.exception.BusinessException;
import com.peoplesphere.spms.security.CurrentUserService;
import com.peoplesphere.spms.service.DepartmentService;
import com.peoplesphere.spms.service.EmployeeService;
import com.peoplesphere.spms.service.LeaveService;
import com.peoplesphere.spms.util.QueryStrings;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/hr/employees")
@PreAuthorize("hasRole('HR')")
public class HrEmployeeController {
    private final EmployeeService employees;
    private final DepartmentService departments;
    private final LeaveService leaves;
    private final CurrentUserService currentUser;

    public HrEmployeeController(EmployeeService employees, DepartmentService departments, LeaveService leaves, CurrentUserService currentUser) {
        this.employees = employees; this.departments = departments; this.leaves = leaves; this.currentUser = currentUser;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q, @RequestParam(required = false) Long departmentId,
                       @RequestParam(required = false) EmploymentStatus status, @RequestParam(defaultValue = "0") int page, Model model) {
        Page<Employee> result = employees.search(q, departmentId, status, page);
        model.addAttribute("page", result);
        model.addAttribute("q", q); model.addAttribute("departmentId", departmentId); model.addAttribute("status", status);
        model.addAttribute("departments", departments.all());
        model.addAttribute("statuses", EmploymentStatus.values());
        model.addAttribute("path", "/hr/employees");
        model.addAttribute("qs", QueryStrings.build("q", q, "departmentId", departmentId, "status", status));
        return "hr/employees";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        EmployeeForm form = new EmployeeForm();
        form.setDateOfJoining(LocalDate.now());
        formModel(model, form, true, null);
        return "hr/employee-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") EmployeeForm form, BindingResult br, Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                Employee e = employees.create(form, currentUser.employee());
                ra.addFlashAttribute("success", "Employee " + e.getEmployeeCode() + " (" + e.getFullName() + ") created.");
                return "redirect:/hr/employees/" + e.getId();
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        formModel(model, form, true, null);
        return "hr/employee-form";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Employee e = employees.get(id);
        model.addAttribute("emp", e);
        model.addAttribute("balances", leaves.ensureBalances(e, LocalDate.now().getYear()));
        model.addAttribute("isSelf", e.getId().equals(currentUser.employee().getId()));
        return "hr/employee-detail";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Employee e = employees.get(id);
        formModel(model, EmployeeForm.from(e), false, e);
        return "hr/employee-form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") EmployeeForm form, BindingResult br,
                         Model model, RedirectAttributes ra) {
        Employee e = employees.get(id);
        if (!br.hasErrors()) {
            try {
                employees.update(id, form, currentUser.employee());
                ra.addFlashAttribute("success", "Employee details updated.");
                return "redirect:/hr/employees/" + id;
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        form.setEmployeeCode(e.getEmployeeCode());
        formModel(model, form, false, e);
        return "hr/employee-form";
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(@PathVariable Long id, RedirectAttributes ra) {
        employees.deactivate(id, currentUser.employee());
        ra.addFlashAttribute("success", "Employee deactivated. Historical records are preserved.");
        return "redirect:/hr/employees/" + id;
    }

    @PostMapping("/{id}/reactivate")
    public String reactivate(@PathVariable Long id, RedirectAttributes ra) {
        employees.reactivate(id, currentUser.employee());
        ra.addFlashAttribute("success", "Employee reactivated.");
        return "redirect:/hr/employees/" + id;
    }

    @PostMapping("/{id}/reset-password")
    public String resetPassword(@PathVariable Long id, @RequestParam String newPassword, RedirectAttributes ra) {
        employees.resetPassword(id, newPassword, currentUser.employee());
        ra.addFlashAttribute("success", "Password reset. Share the temporary password securely and ask the employee to change it.");
        return "redirect:/hr/employees/" + id;
    }

    private void formModel(Model model, EmployeeForm form, boolean isNew, Employee existing) {
        model.addAttribute("form", form);
        model.addAttribute("isNew", isNew);
        model.addAttribute("emp", existing);
        model.addAttribute("departments", departments.all());
        model.addAttribute("roles", Role.values());
        model.addAttribute("statuses", EmploymentStatus.values());
        model.addAttribute("isSelf", existing != null && existing.getId().equals(currentUser.employee().getId()));
    }
}
